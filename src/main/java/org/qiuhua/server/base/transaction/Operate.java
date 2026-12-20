package org.qiuhua.server.base.transaction;



/**
 * 一笔事务实际的资产操作明细。
 */
public sealed interface Operate permits Operate.CurrencyOperate, Operate.ItemOperate {

    /**
     * 货币操作明细
     * @param currencyId 货币id
     * @param amount 数量
     * @param oldBalance 操作之前的数量
     * @param type 操作类型
     */
    record CurrencyOperate(String currencyId, long amount, long oldBalance, String type) implements Operate {
    }

    /**
     * 物品操作明细
     * @param itemId 物品id
     * @param amount 物品数量
     */
    record ItemOperate(String itemId, int amount) implements Operate {
    }
}
