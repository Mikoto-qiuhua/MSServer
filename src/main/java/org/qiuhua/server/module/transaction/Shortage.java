package org.qiuhua.server.module.transaction;

/**
 * 一项资产不足的缺口明细。
 */
public sealed interface Shortage permits Shortage.CurrencyShortage, Shortage.ItemShortage {

    /**
     * @return 费用所需数量
     */
    long required();

    /**
     * @return 按最新状态实际可分配的数量
     */
    long available();

    /**
     * @return 还缺少的数量
     */
    long missing();

    /**
     * 货币缺口。
     *
     * @param currencyId 币种 ID
     * @param required 需要扣除的金额
     * @param available 扣除后仍满足最小值时最多可扣除的金额
     * @param missing 还缺少的金额
     */
    record CurrencyShortage(String currencyId, long required, long available, long missing) implements Shortage {
    }

    /**
     * 物品缺口。物品条目保留提交时的来源约束。
     *
     * @param cost 原始物品费用
     * @param required 需要扣除的数量
     * @param available 可分配的数量
     * @param missing 还缺少的数量
     */
    record ItemShortage(ItemCost cost, long required, long available, long missing) implements Shortage {
    }
}
