package org.qiuhua.server.module.quest.objective;

import net.minestom.server.event.player.PlayerBlockBreakEvent;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.module.player.RPGPlayer;

public class DestroyBlockObjective extends AbstractObjectiveCountable<PlayerBlockBreakEvent> {


    public DestroyBlockObjective(){
        super();
        addCondition("blockId", (task, event) -> {
            String condition = task.getConditions().getOrDefault("blockId", "");
            if(event.getBlock().key().value().equals(condition) || condition.isEmpty()){
                return true;
            }
            return false;
        });
    }


    /**
     * 目标名称
     *
     * @return
     */
    @Override
    public String getName() {
        return "destroy block";
    }

    /**
     * 事件类型
     */
    @Override
    public Class<PlayerBlockBreakEvent> getEventClass() {
        return PlayerBlockBreakEvent.class;
    }

    /**
     * false = 事件被取消也监听
     * true = 无视被取消的事件
     *
     * @return
     */
    @Override
    public boolean ignoreCancelled() {
        return false;
    }

    /**
     * 事件的处理
     *
     * @param event
     */
    @Override
    public void handleEvent(PlayerBlockBreakEvent event) {
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        handlePlayerQuests(rpgPlayer, event);
    }

    /**
     * 每次触发时增加的数量
     *
     * @param questRecord
     * @param task
     * @param event
     * @return
     */
    @Override
    public Double getCount(QuestRecord questRecord, Task task, PlayerBlockBreakEvent event) {
        return 1.0;
    }

}
