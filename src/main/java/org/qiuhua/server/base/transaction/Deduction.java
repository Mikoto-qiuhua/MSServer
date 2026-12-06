package org.qiuhua.server.base.transaction;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 一笔事务实际扣除的资产明细。
 */
public sealed interface Deduction permits Deduction.CurrencyDeduction, Deduction.ItemDeduction {

    /**
     * 货币扣除明细。
     *
     * @param currencyId 币种 ID
     * @param amount 实际扣除金额
     */
    record CurrencyDeduction(String currencyId, long amount) implements Deduction {
    }

    /**
     * 物品扣除明细。
     *
     * @param warehouseId 实际扣除的仓库 UUID，{@code null} 表示普通背包
     * @param slot 背包或仓库中的槽位编号
     * @param itemId 物品库 ID
     * @param amount 实际扣除数量
     */
    record ItemDeduction(@Nullable UUID warehouseId, int slot, String itemId, int amount)
            implements Deduction {
    }
}
