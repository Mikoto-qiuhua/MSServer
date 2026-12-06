package org.qiuhua.server.base.transaction;

/**
 * 一项资产不足的缺口明细。
 */
public sealed interface Shortage permits Shortage.CurrencyShortage, Shortage.ItemShortage {

    /**
     * 必须要的数量
     * @return
     */
    long required();

    /**
     * 已有数量
     * @return
     */
    long available();

    /**
     * 缺少数量
     * @return
     */
    long missing();

    /**
     * 货币缺少
     * @param currencyId 货币id
     * @param required 必须要的数量
     * @param available 已有数量
     * @param missing 缺少数量
     */
    record CurrencyShortage(String currencyId, long required, long available, long missing) implements Shortage { }

    /**
     * 货币缺少
     * @param itemId 物品id
     * @param required 必须要的数量
     * @param available 已有数量
     * @param missing 缺少数量
     */
    record ItemShortage(String itemId, long required, long available, long missing) implements Shortage { }
}