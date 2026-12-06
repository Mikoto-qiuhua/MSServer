package org.qiuhua.server.base.transaction;

import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/**
 * 玩家本次在线会话的扣除队列。所有队列状态统一受 monitor 保护。
 */
public final class PlayerAssetQueue {

    /** 该队列服务的玩家实例。新登录的 RPGPlayer 拥有自己的队列。 */
    private final RPGPlayer player;

    /** 保护等待队列、执行状态和关闭原因。 */
    private final Object monitor = new Object();

    /** 已入队且尚未开始执行的请求，队首最早入队。 */
    private final Deque<Request> waiting = new ArrayDeque<>();

    /** 已经向玩家调度器提交了一个取队首任务。 */
    private boolean scheduled;

    /** 当前事务已取出，仍处于执行或回调阶段。 */
    private boolean running;

    /** 队列的终止状态。null 表示当前会话仍可受理请求。 */
    private Status closedWith;

    /**
     * 创建玩家会话队列。
     *
     * @param player 该队列服务的玩家实例
     */
    public PlayerAssetQueue(RPGPlayer player) {
        this.player = player;
    }

    /**
     * 从任意线程受理请求。进入同步区写入队尾的顺序即执行顺序。
     * 玩家已离线时直接取消包括本请求在内的全部等待事务。
     *
     * @param costs 已固化的费用
     * @param callback 事务结束后接收结果的回调
     */
    void submit(Costs costs, Consumer<Result> callback) {
        Request request = new Request(costs, callback);
        if (!player.isOnline()) {
            close(Status.PLAYER_OFFLINE);
            deliver(request, Result.failed(Status.PLAYER_OFFLINE));
            return;
        }
        Status closed;
        boolean schedule;
        synchronized (monitor) {
            closed = closedWith;
            if (closed == null) {
                waiting.addLast(request);
            }
            schedule = markScheduled();
        }
        if (closed != null) {
            deliver(request, Result.failed(closed));
        } else if (schedule) {
            scheduleNextTick();
        }
    }

    /**
     * 在持有 monitor 时决定是否调度。running 覆盖回调执行时段。
     *
     * @return 是否由当前调用者提交调度任务
     */
    private boolean markScheduled() {
        if (closedWith != null || scheduled || running || waiting.isEmpty()) {
            return false;
        }
        scheduled = true;
        return true;
    }

    /**
     * 交给玩家调度器在所属 tick 取下一笔。调度异常时终止等待请求。
     */
    private void scheduleNextTick() {
        try {
            player.scheduler().scheduleNextTick(this::runNext);
        } catch (RuntimeException failure) {
            MSLogger.error(player, "扣除事务调度失败", failure);
            close(Status.EXECUTION_ERROR);
        }
    }

    /**
     * 推进一笔事务。事务开始与真正扣除前都会检查玩家是否离线，
     * 离线时当前请求失败并取消剩余全部事务。
     */
    private void runNext() {
        Request request;
        synchronized (monitor) {
            scheduled = false;
            if (closedWith != null || running || waiting.isEmpty()) {
                return;
            }
            request = waiting.removeFirst();
            running = true;
        }
        try {
            if (!player.isOnline()) {
                deliver(request, Result.failed(Status.PLAYER_OFFLINE));
                close(Status.PLAYER_OFFLINE);
                return;
            }
            Result result;
            try {
                result = TransactionExecutor.execute(player, request.costs());
            } catch (RuntimeException failure) {
                MSLogger.error(player, "扣除事务执行失败", failure);
                result = Result.failed(Status.EXECUTION_ERROR);
            }
            deliver(request, result);
            if (result.status() == Status.PLAYER_OFFLINE) {
                close(Status.PLAYER_OFFLINE);
            }
        } finally {
            afterRun();
        }
    }

    /**
     * 关闭会话队列。当前事务及其回调结束后，按 FIFO 通知等待请求。
     *
     * @param reason 玩家离线或调度失败
     */
    public void close(Status reason) {
        List<Request> cancelled;
        synchronized (monitor) {
            if (closedWith != null) {
                return;
            }
            closedWith = reason;
            scheduled = false;
            cancelled = running ? List.of() : drainWaiting();
        }
        deliverCancelled(cancelled, reason);
    }

    /**
     * 结束当前事务后启动下一次调度，或通知关闭时剩余的请求。
     */
    private void afterRun() {
        Status closed;
        List<Request> cancelled;
        boolean schedule;
        synchronized (monitor) {
            running = false;
            closed = closedWith;
            cancelled = closed == null ? List.of() : drainWaiting();
            schedule = markScheduled();
        }
        if (closed != null) {
            deliverCancelled(cancelled, closed);
        } else if (schedule) {
            scheduleNextTick();
        }
    }

    /**
     * 在持有 monitor 时依入队顺序取走等待请求。
     *
     * @return 由当前调用者负责结束的请求
     */
    private List<Request> drainWaiting() {
        List<Request> cancelled = List.copyOf(waiting);
        waiting.clear();
        return cancelled;
    }

    /**
     * 在队列锁外通知等待请求的统一结束原因。
     *
     * @param requests 按入队顺序排列的待通知请求
     * @param reason 关闭原因
     */
    private void deliverCancelled(List<Request> requests, Status reason) {
        Result result = Result.failed(reason);
        for (Request request : requests) {
            deliver(request, result);
        }
    }

    /**
     * 执行一次结果回调，记录业务回调抛出的异常。
     *
     * @param request 已完成或已取消的请求
     * @param result 事务结果
     */
    private void deliver(Request request, Result result) {
        try {
            request.callback().accept(result);
        } catch (RuntimeException failure) {
            MSLogger.error(player, "扣除事务结果回调失败", failure);
        }
    }

    /**
     * 队列内部保存的一项请求。
     *
     * @param costs 不可变费用
     * @param callback 本次请求的完成回调
     */
    private record Request(Costs costs, Consumer<Result> callback) {
    }
}
