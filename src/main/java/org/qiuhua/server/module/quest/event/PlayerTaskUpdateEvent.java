package org.qiuhua.server.module.quest.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.Quest;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;

/**
 * 玩家任务条目进度发生更新后的通知事件。
 */
@Getter
public class PlayerTaskUpdateEvent implements PlayerEvent {

    private final RPGPlayer player;
    private final Quest quest;
    private final QuestRecord questRecord;
    private final Task task;

    /**
     * 创建玩家任务条目更新事件。
     *
     * @param player 更新条目的玩家
     * @param quest 当前活动任务
     * @param questRecord 任务记录
     * @param task 发生进度更新的任务条目
     */
    public PlayerTaskUpdateEvent(RPGPlayer player, Quest quest, QuestRecord questRecord, Task task) {
        this.player = player;
        this.quest = quest;
        this.questRecord = questRecord;
        this.task = task;
    }
}
