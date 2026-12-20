package org.qiuhua.server.base.transaction;

/**
 * 事务结果状态，按检查或执行的结果确定。
 */
public enum Status {
    /** 全部资产已完成。 */
    SUCCESS,
    /** 至少一项资产失败。 */
    INSUFFICIENT,
    /** 玩家资产尚未加载完毕。 */
    PLAYER_NOT_READY,
    /** 玩家会话已结束。 */
    PLAYER_OFFLINE,
    /** 调度失败或运行中发生异常。 */
    EXECUTION_ERROR,
    /** 业务前置检查拒绝执行，未扣除资产。 */
    PRECHECK_FAILED,
    /** 调用方取消了尚未执行的事务。 */
    CANCELLED
}
