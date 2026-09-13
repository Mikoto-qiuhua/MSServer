package org.qiuhua.server.module.dungeon;

public enum DungeonState {

    /**
     * 加载中：已创建，正在异步加载存档全部区块。
     */
    LOADING,

    /**
     * 准备中：区块已就绪，建立触发器、加载脚本、生成初始内容。
     */
    PREPARING,

    /**
     * 运行中：玩家可操作，脚本与计时生效。
     */
    RUNNING,

    /**
     * 结算中：已锁定结果，停止接受新事件并生成结算快照。
     */
    FINISHING,

    /**
     * 已结束：奖励发放完成，实例待移除或已移除。
     */
    FINISHED




}
