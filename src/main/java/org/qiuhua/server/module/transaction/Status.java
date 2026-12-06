package org.qiuhua.server.module.transaction;

/**
 * 事务结果状态，按检查或执行的结果确定。
 */
public enum Status {
    /** 全部资产已扣除。 */
    SUCCESS,
    /** 至少一项资产不足。 */
    INSUFFICIENT,
    /** 费用不合法或来源不属于该玩家。 */
    INVALID_COST,
    /** 玩家资产尚未加载完毕。 */
    PLAYER_NOT_READY,
    /** 玩家会话已结束。 */
    PLAYER_OFFLINE,
    /** 调度失败或运行中发生异常。 */
    EXECUTION_ERROR
}
