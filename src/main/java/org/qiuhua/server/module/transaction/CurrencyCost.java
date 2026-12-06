package org.qiuhua.server.module.transaction;

/**
 * 单项货币费用。
 *
 * @param currencyId 已配置的币种 ID
 * @param amount 需要扣除的正整数金额
 */
public record CurrencyCost(String currencyId, long amount) {
}
