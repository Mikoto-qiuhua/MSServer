package org.qiuhua.server.module.transaction;

import org.qiuhua.server.module.player.RPGPlayer;

import java.util.function.Consumer;

/**
 * 事务编排入口，提供预检和正式提交。
 */
public interface AssetTransactions {

    /**
     * 在玩家所属 tick 只读检查费用。
     *
     * @param player 费用所属玩家
     * @param costs 待检查的费用快照
     * @return 可执行标记和缺口明细
     */
    Preview preview(RPGPlayer player, Costs costs);

    /**
     * 将请求添加到玩家会话的队尾，支持从多个线程调用。
     *
     * @param player 费用所属玩家
     * @param costs 本次扣除的费用快照
     * @param callback 完成回调，收到整笔事务结果
     */
    void submit(RPGPlayer player, Costs costs, Consumer<Result> callback);
}
