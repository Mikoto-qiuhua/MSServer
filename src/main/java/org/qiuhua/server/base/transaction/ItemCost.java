package org.qiuhua.server.base.transaction;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 单项物品费用，仅按物品库 ID 匹配。
 *
 * <p>背包与仓库可以同时启用，同时启用时优先扣除背包，背包不足的部分再从仓库扣除。
 * 启用仓库但 {@code warehouseId} 为 {@code null} 时会在玩家全部仓库中查找。</p>
 *
 * @param itemId 物品库 ID
 * @param amount 需要扣除的正整数数量
 * @param backpack 是否从普通背包扣除
 * @param warehouse 是否从个人仓库扣除
 * @param warehouseId 指定仓库 UUID，为 {@code null} 表示全部仓库
 */
public record ItemCost(String itemId, int amount, boolean backpack, boolean warehouse,
                       @Nullable UUID warehouseId) {

    /**
     * 创建一个只从背包扣除的物品费用。
     *
     * @param itemId 物品库 ID
     * @param amount 数量
     * @return 物品费用
     */
    public static ItemCost backpack(String itemId, int amount) {
        return new ItemCost(itemId, amount, true, false, null);
    }

    /**
     * 创建一个只从指定仓库扣除的物品费用。
     *
     * @param itemId 物品库 ID
     * @param amount 数量
     * @param warehouseId 仓库 UUID，为 {@code null} 表示全部仓库
     * @return 物品费用
     */
    public static ItemCost warehouse(String itemId, int amount, @Nullable UUID warehouseId) {
        return new ItemCost(itemId, amount, false, true, warehouseId);
    }

    /**
     * 创建一个同时允许背包和仓库的物品费用，背包优先。
     *
     * @param itemId 物品库 ID
     * @param amount 数量
     * @param warehouseId 仓库 UUID，为 {@code null} 表示全部仓库
     * @return 物品费用
     */
    public static ItemCost backpackAndWarehouse(String itemId, int amount, @Nullable UUID warehouseId) {
        return new ItemCost(itemId, amount, true, true, warehouseId);
    }
}
