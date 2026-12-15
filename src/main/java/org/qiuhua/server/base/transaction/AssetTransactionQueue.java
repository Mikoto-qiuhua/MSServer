package org.qiuhua.server.base.transaction;

import net.minestom.server.timer.Task;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** 玩家当前会话的资产事务队列，允许从其他线程提交。 */
public final class AssetTransactionQueue {
















    private final RPGPlayer player;
    private final Deque<PendingTransaction> pending = new ArrayDeque<>();

    /** 断线后永久关闭当前会话的队列。 */
    private volatile boolean closed;

    /** 已安排或正在执行的玩家 tick 任务。 */
    private Task drainTask;

    public AssetTransactionQueue(RPGPlayer player) {
        this.player = player;
    }

    public void submit(AssetTransaction assetTransaction, Supplier<Result> execute, Consumer<Result> callback) {
        PendingTransaction transaction = new PendingTransaction(assetTransaction, execute, callback);
        Status rejected;
        try {
            synchronized (this) {
                if (isOffline()) {
                    rejected = Status.PLAYER_OFFLINE;
                } else if (player.getPlayerState() != PlayerState.Ready) {
                    rejected = Status.PLAYER_NOT_READY;
                } else {
                    // 调度和入队共用同一把锁，tick 取出事务前一定能看到本次入队。
                    if (drainTask == null) {
                        drainTask = player.scheduler().scheduleNextTick(this::drain);
                    }
                    pending.addLast(transaction);
                    return;
                }
            }
        } catch (RuntimeException exception) {
            MSLogger.error(player, "调度资产事务失败", exception);
            complete(transaction, Result.failed(Status.EXECUTION_ERROR));
            return;
        }
        if (rejected == Status.PLAYER_OFFLINE) {
            cancelOnDisconnect();
        }
        complete(transaction, Result.failed(rejected));
    }

    public boolean isOffline() {
        return closed || !player.isOnline() || player.isRemoved();
    }

    /** 与 tick 取出事务、断线清理共用队列锁，移除成功后在锁外回调。 */
    public boolean cancel(AssetTransaction assetTransaction) {
        PendingTransaction cancelled = null;
        synchronized (this) {
            var iterator = pending.iterator();
            while (iterator.hasNext()) {
                PendingTransaction transaction = iterator.next();
                if (transaction.assetTransaction() == assetTransaction) {
                    iterator.remove();
                    cancelled = transaction;
                    break;
                }
            }
        }
        if (cancelled == null) return false;
        complete(cancelled, Result.failed(Status.CANCELLED));
        return true;
    }

    /** 关闭当前会话并立即回调所有尚未开始的事务。 */
    public void cancelOnDisconnect() {
        List<PendingTransaction> cancelled;
        synchronized (this) {
            if (closed) return;
            closed = true;
            if (drainTask != null) {
                drainTask.cancel();
                drainTask = null;
            }
            cancelled = List.copyOf(pending);
            pending.clear();
        }
        Result result = Result.failed(Status.PLAYER_OFFLINE);
        for (PendingTransaction transaction : cancelled) {
            complete(transaction, result);
        }
    }

    /** 首次入队触发一次调度，每笔结果回调返回后再取下一笔。 */
    private void drain() {
        while (true) {
            PendingTransaction transaction;
            synchronized (this) {
                if (isOffline()) break;
                transaction = pending.pollFirst();
                if (transaction == null) {
                    drainTask = null;
                    return;
                }
            }

            Result result;
            try {
                result = transaction.execute().get();
            } catch (RuntimeException exception) {
                MSLogger.error(player, "执行资产事务失败", exception);
                result = Result.failed(Status.EXECUTION_ERROR);
            }
            complete(transaction, result);
        }
        cancelOnDisconnect();
    }

    private void complete(PendingTransaction transaction, Result result) {
        try {
            transaction.callback().accept(result);
        } catch (RuntimeException | AssertionError exception) {
            // 结果已确定，业务回调失败后仍需完成其他事务的回调。
            MSLogger.error(player, "资产事务结果回调失败", exception);
        }
    }

    private record PendingTransaction(AssetTransaction assetTransaction, Supplier<Result> execute, Consumer<Result> callback) {
    }
}
