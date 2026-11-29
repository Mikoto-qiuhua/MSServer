package org.qiuhua.server.module.quest.objective;

import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.module.dungeon.DungeonResult;
import org.qiuhua.server.module.monster.event.GatherableDepletedEvent;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

import java.util.List;

/** 按耗尽次数统计采集物的任务目标。 */
public class GatherableDepletedObjective extends AbstractObjectiveCountable<GatherableDepletedEvent> {

    public GatherableDepletedObjective() {
        super();
        addCondition("gatherableId", (task, event) -> {
            String id = task.getConditions().getOrDefault("gatherableId", "");
            return id.isEmpty() || id.equals(event.getEntity().getMonsterId());
        });
    }

    @Override
    public String getName() {
        return "deplete gatherable";
    }

    @Override
    public Class<GatherableDepletedEvent> getEventClass() {
        return GatherableDepletedEvent.class;
    }

    @Override
    public boolean ignoreCancelled() {
        return true;
    }

    @Override
    public void handleEvent(GatherableDepletedEvent event) {
        var player = event.getPlayer();
        handlePlayerQuests(player, event);
        if (!(event.getInstance() instanceof DungeonWorldInstance dungeon) || !dungeon.isAlive()) return;
        QuestRecord record = dungeon.getDungeonQuestRecord();
        if (record == null) return;
        List<Task> tasks = dungeon.getDungeonTasks();
        handleTasks(record, tasks, event, player, dungeon, () -> {
            if (record.isAllRequiredTasksCompleted(tasks)) {
                dungeon.startFinishing(DungeonResult.SUCCESS);
            }
        });
    }

    @Override
    public Double getCount(QuestRecord questRecord, Task task, GatherableDepletedEvent event) {
        return 1.0;
    }
}
