package org.qiuhua.server.module.transaction;

import java.util.List;

/**
 * 单项物品费用。
 *
 * @param matcher 由物品库 ID、原版材质或所需属性构成的不可变匹配条件
 * @param amount 需要扣除的正整数数量
 * @param sources 允许使用的来源，按业务指定的优先级排列
 */
public record ItemCost(ItemMatcher matcher, int amount, List<ItemSource> sources) {

    /**
     * 固化来源顺序，队列等待期间沿用提交时的费用条件。
     */
    public ItemCost {
        sources = List.copyOf(sources);
    }
}
