package org.qiuhua.server.module.transaction;

import java.util.List;

/**
 * 一笔事务的完整费用，允许只包含部分资产类型。
 *
 * @param currencies 货币扣除项
 * @param items 物品扣除项
 */
public record Costs(List<CurrencyCost> currencies, List<ItemCost> items) {

    /**
     * 固化调用方传入的列表，供跨线程入队和后续预检使用。
     */
    public Costs {
        currencies = List.copyOf(currencies);
        items = List.copyOf(items);
    }
}
