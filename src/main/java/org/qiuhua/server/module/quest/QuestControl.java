package org.qiuhua.server.module.quest;

import lombok.Getter;
import org.qiuhua.server.arcartx.core.config.waypoint.TrackData;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.time.LocalDateTime;

/**
 * 任务管控
 */
public class QuestControl {

    /**
     * 允许重复完成的次数
     */
    @Getter
    private final int repeatComplete;

    /**
     * 任务超时
     * 按接取任务的时间计算
     * 这里是秒
     */
    @Getter
    private final int timeOut;

    /**
     * 任务的结束时间
     * 通常是固定的时间结束
     */
    @Getter
    private final LocalDateTime endTime;

    /**
     * 在ui内是否可以直接接取任务
     */
    @Getter
    private final boolean receive;

    /**
     * 在ui内是否可以直接取消任务
     */
    @Getter
    private final boolean cancelled;

    /**
     * 玩家登录成功后是否自动尝试接取任务。
     */
    @Getter
    private final boolean autoReceive;



    public QuestControl(ConfigurationSection config){
        repeatComplete = config.getInt("repeatComplete", 1);
        timeOut = config.getInt("timeOut", -1);
        endTime = TimeUtils.parseSafe(config.getString("endTime", ""));
        receive = config.getBoolean("receive", true);
        cancelled = config.getBoolean("cancelled", false);
        autoReceive = config.getBoolean("autoReceive", false);
    }

    /**
     * 任务是否到达了结束时间
     * @return
     */
    public boolean isEndTime(){
        if(endTime == null) return false;
        return TimeUtils.isExpired(endTime);
    }

    /**
     * 任务是否超时
     * @return
     */
    public boolean istTimeOut(QuestRecord questRecord){
        Long startTime = questRecord.getStartTime();
        if(startTime == null || timeOut == -1) return false;
        long endTime = startTime + (timeOut * 1000L);
        long nowTime = System.currentTimeMillis();
        return nowTime >= endTime;
    }




}
