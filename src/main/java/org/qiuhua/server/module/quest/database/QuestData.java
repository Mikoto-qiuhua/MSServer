package org.qiuhua.server.module.quest.database;

import lombok.Getter;
import org.qiuhua.server.module.quest.Quest;
import org.qiuhua.server.module.quest.QuestRecord;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 玩家任务模块的持久化数据载体。
 *
 * <p>该对象只保存普通玩家任务，不保存地牢任务。任务记录保存全部历史进度，
 * 活动任务 ID 集合用于恢复当前仍在进行中的 {@link Quest} 运行实例。</p>
 */
public class QuestData {

    /** 当前任务数据结构版本。 */
    public static final int CURRENT_VERSION = 1;

    @Getter
    private int dataVersion = CURRENT_VERSION;

    @Getter
    private final Map<String, QuestRecord> questRecordMap = new LinkedHashMap<>();

    @Getter
    private final Set<String> activeQuestIds = new LinkedHashSet<>();

    /**
     * 创建空的任务持久化数据。
     */
    public QuestData() {
    }

    /**
     * 创建任务持久化数据快照。
     *
     * @param questRecordMap 任务记录快照
     * @param activeQuestIds 当前活动任务 ID
     */
    public QuestData(Map<String, QuestRecord> questRecordMap, Set<String> activeQuestIds) {
        this.questRecordMap.putAll(questRecordMap);
        this.activeQuestIds.addAll(activeQuestIds);
    }
}
