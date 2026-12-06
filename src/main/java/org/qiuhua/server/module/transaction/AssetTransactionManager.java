package org.qiuhua.server.module.transaction;

import org.qiuhua.server.module.player.RPGPlayer;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 玩家资产事务入口。
 *
 * <p>业务通过 {@link #getInstance()} 获取统一入口。提交支持从任意线程调用，
 * 实际资产操作由玩家所属 tick 的 FIFO 队列执行。</p>
 */
public final class AssetTransactionManager implements AssetTransactions {

    private static final AssetTransactionManager INSTANCE = new AssetTransactionManager();

    private AssetTransactionManager() {
    }

    /**
     * @return 全局事务入口
     */
    public static AssetTransactions getInstance() {
        return INSTANCE;
    }

    /**
     * 以失败结果结束玩家当前会话中等待的事务。
     *
     * @param player 目标玩家
     * @param reason 结束原因
     */
    public static void closeSession(RPGPlayer player, Status reason) {
        if (player == null) {
            return;
        }
        player.getAssetQueue().close(reason);
    }

    /**
     * 在玩家所属 tick 只读检查费用。
     *
     * @param player 费用所属玩家
     * @param costs 待检查的费用快照
     * @return 可执行标记和缺口明细
     */
    @Override
    public Preview preview(RPGPlayer player, Costs costs) {
        if (player == null || costs == null) {
            return new Preview(false, List.of());
        }
        if (!player.isOnline()) {
            return new Preview(false, List.of());
        }
        if (!player.getLoginData().isLoginSuccessful() || !player.isDataLoadingComplete()) {
            return new Preview(false, List.of());
        }
        Plan plan = AssetPlanner.build(player, costs);
        return new Preview(plan.ready(), plan.shortages());
    }

    /**
     * 将请求添加到玩家会话的队尾，支持从多个线程调用。
     *
     * @param player 费用所属玩家
     * @param costs 本次扣除的费用快照
     * @param callback 完成回调，收到整笔事务结果
     */
    @Override
    public void submit(RPGPlayer player, Costs costs, Consumer<Result> callback) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(costs, "costs");
        Objects.requireNonNull(callback, "callback");
        player.getAssetQueue().submit(costs, callback);
    }
}
