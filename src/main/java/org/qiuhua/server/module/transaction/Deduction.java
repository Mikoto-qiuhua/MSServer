package org.qiuhua.server.module.transaction;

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
     * @param source 物品来源
     * @param slot 来源中的槽位编号
     * @param itemId 物品库 ID，原版物品为 {@code null}
     * @param material 物品材质名称
     * @param amount 实际扣除数量
     */
    record ItemDeduction(ItemSource source, int slot, String itemId, String material, int amount) implements Deduction {
    }
}
