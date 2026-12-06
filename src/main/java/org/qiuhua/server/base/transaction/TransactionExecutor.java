package org.qiuhua.server.base.transaction;

import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;
import java.util.Map;

/**
 * 在玩家所属 tick 对同一份内存资产执行正式扣除。
 */
final class TransactionExecutor {

    private TransactionExecutor() {
    }

    /**
     * 在玩家所属 tick 执行一笔扣除。
     * 事务开始与真正写入前各检查一次在线状态，离线时不产生任何扣除。
     *
     * @param player 资产所属玩家会话
     * @param costs 入队时固化的费用
     * @return 本次扣除的实际结果
     */
    static Result execute(RPGPlayer player, Costs costs) {
        if (!player.isOnline()) {
            return Result.failed(Status.PLAYER_OFFLINE);
        }
        if (!player.getLoginData().isLoginSuccessful() || !player.isDataLoadingComplete()) {
            return Result.failed(Status.PLAYER_NOT_READY);
        }

        Plan plan = Planner.build(player, costs);
        if (!plan.ready()) {
            return plan.result();
        }
        // 真正写入前再次确认在线，避免规划期间会话结束
        if (!player.isOnline()) {
            return Result.failed(Status.PLAYER_OFFLINE);
        }
        applyChanges(plan.changes());
        try {
            plan.publishChanges();
        } catch (RuntimeException failure) {
            MSLogger.error(player, "扣除后同步资产失败", failure);
        }
        return plan.result();
    }

    /**
     * 在玩家所属 tick 应用已校验的内存变更。
     * 写入和恢复操作只更新资产值，通知在成功返回后统一发布。
     *
     * @param changes 每个币种或实际槽位对应的唯一变更
     * @throws RuntimeException 写入失败时完成反向恢复后重新抛出原异常
     */
    static void applyChanges(List<AssetChange> changes) {
        int attempted = 0;
        try {
            while (attempted < changes.size()) {
                AssetChange change = changes.get(attempted++);
                change.apply().run();
            }
        } catch (RuntimeException failure) {
            // 包含最后一次尝试，写入动作可能在完成部分赋值后抛出异常。
            for (int index = attempted - 1; index >= 0; index--) {
                changes.get(index).restore().run();
            }
            throw failure;
        }
    }

    /**
     * 为一个货币余额创建精确写入和恢复操作。
     *
     * @param wallet 当前玩家的内存余额表
     * @param currencyId 已校验的币种 ID
     * @param before 原值，null 表示原来没有余额条目
     * @param after 扣除后的余额值
     * @return 只包含当前币种写入和恢复的变更
     */
    static AssetChange balanceChange(Map<String, Long> wallet, String currencyId,
                                     Long before, long after) {
        return new AssetChange(
                () -> wallet.put(currencyId, after),
                () -> {
                    if (before == null) {
                        wallet.remove(currencyId);
                    } else {
                        wallet.put(currencyId, before);
                    }
                });
    }
}
