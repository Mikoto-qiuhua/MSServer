package org.qiuhua.server.base.transaction;



/**
 * 一笔事务实际扣除的资产明细。
 */
public sealed interface Deduction permits Deduction.CurrencyDeduction, Deduction.ItemDeduction {

    /**
     * 货币扣除明细
     * @param currencyId
     * @param amount
     * @param newBalance
     */
    record CurrencyDeduction(String currencyId, long amount, long newBalance) implements Deduction {
    }

    /**
     * 物品扣除明细
     * @param itemId
     * @param amount
     */
    record ItemDeduction(String itemId, int amount) implements Deduction {
    }
}
