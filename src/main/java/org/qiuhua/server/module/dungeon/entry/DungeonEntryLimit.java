package org.qiuhua.server.module.dungeon.entry;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.time.LocalDate;
import java.time.temporal.WeekFields;

public class DungeonEntryLimit {

    /**
     * 当前主题的进入限制类型。
     */
    @Getter
    private final DungeonEntryLimitType type;

    /**
     * 当前主题在一个周期内允许成功通关的最大次数。
     */
    @Getter
    protected final int total;



    public DungeonEntryLimit(@Nullable ConfigurationSection config) {
        if (config == null) {
            type =  DungeonEntryLimitType.NONE;
            total = 0;
        }else {
            type = DungeonEntryLimitType.parse(config.getString("type", "NONE"));
            total = config.getInt("total", 1);
        }
    }


    /**
     * 根据服务器本地时区计算当前进入限制周期。
     * <p>
     * DAILY 返回 {@code yyyy-MM-dd} 格式的日期标识；WEEKLY 使用 ISO 周规则，
     * 返回 {@code 周基年-W周序号} 格式的标识，例如 {@code 2026-W34}。玩家主题进度通过
     * 此标识判断已记录的周期次数是否过期，并在周期变化后重置周期次数。
     * </p>
     * <p>
     * 本方法只提供主题侧的周期计算结果，不保存玩家次数，也不参与次数上限的定义。
     * </p>
     *
     * @return 每日限制返回日期标识，每周限制返回周基年与周序号，其他类型返回 {@code NONE}
     */
    public String getCurrentEntryPeriod(){
        LocalDate date = LocalDate.now();
        if(type == DungeonEntryLimitType.DAILY) return date.toString();
        if(type == DungeonEntryLimitType.WEEKLY){
            WeekFields weekFields = WeekFields.ISO;
            return date.get(weekFields.weekBasedYear()) + "-W" + String.format("%02d", date.get(weekFields.weekOfWeekBasedYear()));
        }
        return "NONE";
    }

}
