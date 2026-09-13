package org.qiuhua.server.module.dungeon;

public enum DungeonResult {
    /**
     * 通关成功：全部通关条件完成。
     * <p>触发深度解锁与通关奖励发放。</p>
     */
    SUCCESS,

    /**
     * 失败：全队死亡次数耗尽、全队投票结束或异常导致的非超时失败。
     * <p>玩家深度记录不变，仅发放失败奖励。</p>
     */
    FAILED,

    /**
     * 超时：剩余时间耗尽。
     * <p>按失败结算处理，但 {@code result} 字段单独标记以便运营统计区分。</p>
     */
    TIMEOUT
}
