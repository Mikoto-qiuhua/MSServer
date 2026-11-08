package org.qiuhua.server.module.dungeon.data;

import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.base.dungeon.AbstractDungeonTheme;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.dungeon.config.DungeonConfig;
import org.qiuhua.server.module.dungeon.entry.DungeonEntryLimitType;
import org.qiuhua.server.utils.FixedSizeQueue;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;


public class DungeonThemePlayerData {

    /**
     * 当前最高已解锁深度
     */
    @Getter
    private int depth;

    /**
     * 当前周期成功通关数
     */
    @Getter
    private int periodClears = 0;

    /**
     * 当前周期次数所属的周期标识。
     */
    @Getter
    private String period = "";

    /**
     * 累计通关次数
     */
    @Getter
    private int totalClears = 0;

    /**
     * 累计进入次数
     */
    @Getter @Setter
    private int totalAttempts = 0;

    @Getter
    private final String themId;

    /**
     * 当前主题最近几次的地牢记录
     */
    private final FixedSizeQueue<UUID> dungeon_Records = new FixedSizeQueue<>(DungeonConfig.dungeonRecordSize);

    /**
     * 创建指定地牢主题的初始挑战进度。
     * @param dungeonTheme 主题对象
     */
    public DungeonThemePlayerData(AbstractDungeonTheme dungeonTheme) {
        this.depth = dungeonTheme.getDefaultDepth();
        this.themId = dungeonTheme.getThemeId();
    }

    /**
     * 从持久化字段恢复主题挑战数据。
     * @param themeId 地牢主题 ID
     * @param depth 已解锁深度
     * @param period 当前周期标识
     * @param periodClears 当前周期通关次数
     * @param totalClears 累计通关次数
     * @param totalAttempts 累计进入次数
     * @param records 最近地牢记录 UUID
     */
    public DungeonThemePlayerData(String themeId, int depth, String period, int periodClears,
                                  int totalClears, int totalAttempts, Iterable<UUID> records) {
        this.themId = themeId;
        this.depth = depth;
        this.period = period == null ? "" : period;
        this.periodClears = periodClears;
        this.totalClears = totalClears;
        this.totalAttempts = totalAttempts;
        if(records != null) records.forEach(dungeon_Records::addLast);
    }


    /**
     * 获取最近地牢记录。
     * @return 记录 UUID 列表
     */
    public java.util.List<UUID> getDungeonRecords(){
        return dungeon_Records.getAll();
    }

    /**
     * 同步当前主题周期，并在周期变化时重置周期通关次数。
     */
    public void syncPeriod(){
        AbstractDungeonTheme dungeonTheme = DungeonManager.themeMap.get(themId);
        String currentPeriod = dungeonTheme.getDungeonEntryLimit().getCurrentEntryPeriod();
        if(period.equals(currentPeriod)) return;
        period = currentPeriod;
        periodClears = 0;
    }

    /**
     * 判断当前周期的成功通关次数是否尚未达到主题上限。
     * 会自动同步周期
     * <p>
     * {@link #getPeriodClears()} 属于当前日期或当前周。
     * </p>
     *
     * @return 仍有可用次数返回 {@code true}
     */
    public boolean hasEntryTimes(){
        syncPeriod();
        AbstractDungeonTheme dungeonTheme = DungeonManager.themeMap.get(themId);
        if(dungeonTheme.getDungeonEntryLimit().getType() == DungeonEntryLimitType.NONE) return true;
        int total = dungeonTheme.getDungeonEntryLimit().getTotal();
        return periodClears < total;
    }

    /**
     * 增加一次当前周期成功通关计数和累计通关计数。
     * <p>
     * 仅应在副本成功结算，并确认玩家在线且仍位于该副本实例时调用。调用前必须先同步
     * 当前主题周期，失败、超时、主动结束和离开副本均不得调用此方法。
     * </p>
     */
    public void addPeriodClear(){
        periodClears++;
        totalClears++;
    }

    /**
     * 设置地牢深度，超过主题最大深度时保持原值。
     * @param depth 目标深度
     */
    public void setDepth(int depth){
        AbstractDungeonTheme dungeonTheme = DungeonManager.themeMap.get(themId);
        if(depth > dungeonTheme.getMaxDepth()) return;
        this.depth = depth;
        MSLogger.debug("当前深度设置为 {}", depth);
    }

    /**
     * 增加一次累计进入次数。
     */
    public void addTotalAttempts(){
        totalAttempts++;
    }

    /**
     * 添加一条最近地牢记录。
     * @param recordId 地牢对局 UUID
     */
    public void addDungeonRecord(UUID recordId){
        if(recordId != null) dungeon_Records.addFirst(recordId);
    }

}
