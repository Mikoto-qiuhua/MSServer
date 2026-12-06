package org.qiuhua.server.base.transaction;

import lombok.Getter;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 一次玩家资产扣除事务。可在任意业务位置创建并执行，实际扣除由玩家所属 tick 的队列完成。
 */
@Getter
public final class AssetTransaction {

    private final RPGPlayer player;
    private final Costs costs;

    /**
     * 创建一笔事务。
     *
     * @param player 资产所属玩家
     * @param costs 费用快照
     */
    public AssetTransaction(RPGPlayer player, Costs costs) {
        this.player = Objects.requireNonNull(player, "player");
        this.costs = Objects.requireNonNull(costs, "costs");
    }

    /**
     * 创建一笔事务。
     *
     * @param player 资产所属玩家
     * @param costs 费用快照
     * @return 事务对象
     */
    public static AssetTransaction of(RPGPlayer player, Costs costs) {
        return new AssetTransaction(player, costs);
    }

    /**
     * 在玩家所属 tick 只读检查费用。
     *
     * @return 可执行标记和缺口明细
     */
    public Preview preview() {
        if (!player.isOnline()) {
            return new Preview(false, List.of());
        }
        if (!player.getLoginData().isLoginSuccessful() || !player.isDataLoadingComplete()) {
            return new Preview(false, List.of());
        }
        Plan plan = Planner.build(player, costs);
        return new Preview(plan.ready(), plan.shortages());
    }

    /**
     * 将本事务添加到玩家会话队尾。
     *
     * @param callback 完成回调，收到整笔事务结果
     */
    public void submit(Consumer<Result> callback) {
        Objects.requireNonNull(callback, "callback");
        player.getAssetQueue().submit(costs, callback);
    }

    /**
     * 以失败结果结束玩家当前会话中等待的事务。
     *
     * @param player 目标玩家
     * @param reason 结束原因
     */
    public static void cancelAll(RPGPlayer player, Status reason) {
        if (player != null) {
            player.getAssetQueue().close(reason);
        }
    }
}
