package org.qiuhua.server.module.quest.objective;

import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.module.dungeon.DungeonResult;
import org.qiuhua.server.module.monster.event.MonsterDeathEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

import java.util.List;

/**
 * 处理玩家击杀怪物和地牢内怪物死亡的任务目标。
 */
public class KillMonsterObjective extends AbstractObjectiveCountable<MonsterDeathEvent> {

    /**
     * 创建实体死亡任务目标。
     */
    public KillMonsterObjective() {
        super();
        addCondition("monsterId", (task, event) -> {
            String id = task.getConditions().getOrDefault("monsterId", "");
            return id.isEmpty() || id.equals(event.getEntity().getMonsterId());
        });
    }

    @Override
    public String getName() {
        return "kill monster";
    }

    @Override
    public Class<MonsterDeathEvent> getEventClass() {
        return MonsterDeathEvent.class;
    }

    @Override
    public boolean ignoreCancelled() {
        return true;
    }

    @Override
    public void handleEvent(MonsterDeathEvent event) {
        if(event.getKiller() instanceof RPGPlayer rpgPlayer) {
            handlePlayerQuests(rpgPlayer, event);
            if (!(event.getInstance() instanceof DungeonWorldInstance dungeon) || !dungeon.isAlive()) return;
            QuestRecord record = dungeon.getDungeonQuestRecord();
            if (record == null) return;
            List<Task> tasks = dungeon.getDungeonTasks();
            handleTasks(record, tasks, event, rpgPlayer, dungeon, () -> {
                if (record.isAllRequiredTasksCompleted(tasks)) {
                    dungeon.startFinishing(DungeonResult.SUCCESS);
                }
            });
        }
    }

    @Override
    public Double getCount(QuestRecord questRecord, Task task, MonsterDeathEvent event) {
        return 1.0;
    }

}
