package org.qiuhua.server.module.quest.event;

import lombok.Getter;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

/**
 * 地牢任务条目进度发生更新后的通知事件。
 */
@Getter
public class DungeonTaskUpdateEvent implements InstanceEvent{

    private final DungeonWorldInstance instance;
    private final RPGPlayer player;
    private final QuestRecord questRecord;
    private final Task task;

    /**
     * 创建地牢任务条目更新事件。
     *
     * @param dungeon 任务所属地牢实例
     * @param player 更新条目的玩家
     * @param questRecord 地牢任务记录
     * @param task 发生进度更新的任务条目
     */
    public DungeonTaskUpdateEvent(DungeonWorldInstance dungeon, RPGPlayer player, QuestRecord questRecord, Task task) {
        this.instance = dungeon;
        this.player = player;
        this.questRecord = questRecord;
        this.task = task;
    }

}
