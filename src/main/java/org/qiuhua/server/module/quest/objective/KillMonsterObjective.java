package org.qiuhua.server.module.quest.objective;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.entity.EntityDeathEvent;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.module.dungeon.DungeonResult;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

/**
 * 处理玩家击杀怪物和地牢内怪物死亡的任务目标。
 */
public class KillMonsterObjective extends AbstractObjectiveCountable<EntityDeathEvent> {

    /**
     * 创建实体死亡任务目标。
     */
    public KillMonsterObjective() {
        super();
        addCondition("monsterId", (task, event) -> {
            if(!(event.getEntity() instanceof AbstractMonsterEntity<?> monster)) return false;
            String monsterId = task.getConditions().get("monsterId");
            return monsterId == null || monsterId.isEmpty() || monsterId.equals(monster.getMonsterId());
        });
    }

    @Override
    public String getName() {
        return "kill monster";
    }

    @Override
    public Class<EntityDeathEvent> getEventClass() {
        return EntityDeathEvent.class;
    }

    @Override
    public boolean ignoreCancelled() {
        return true;
    }

    @Override
    public void handleEvent(EntityDeathEvent event) {
        if(!(event.getEntity() instanceof AbstractMonsterEntity<?> monster)) return;
        Damage damage = monster.getLastDamageSource();
        Entity attacker = damage == null ? null : damage.getAttacker();
        if(attacker instanceof RPGPlayer rpgPlayer) {
            handlePlayerQuests(rpgPlayer, event);
            if(rpgPlayer.getInstance() instanceof DungeonWorldInstance dungeonWorldInstance && dungeonWorldInstance.isAlive()) {
                QuestRecord record = dungeonWorldInstance.getDungeonQuestRecord();
                if(record == null) return;
                handleTasks(record, dungeonWorldInstance.getDungeonTasks(), event, rpgPlayer, dungeonWorldInstance, ()->{
                    if(record.isAllRequiredTasksCompleted(dungeonWorldInstance.getDungeonTasks())) {
                        dungeonWorldInstance.startFinishing(DungeonResult.SUCCESS);
                    }
                });

            }
        }
    }

    @Override
    public Double getCount(QuestRecord questRecord, Task task, EntityDeathEvent event) {
        return 1.0;
    }

}
