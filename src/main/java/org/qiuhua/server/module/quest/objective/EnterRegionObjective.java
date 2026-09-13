package org.qiuhua.server.module.quest.objective;

import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.region.event.RegionEvent;

/**
 * 玩家进入指定区域时完成任务条目。
 */
public class EnterRegionObjective extends AbstractObjectiveCountable<RegionEvent.Enter> {

    /**
     * 创建区域进入目标并注册区域进入事件监听器。
     */
    public EnterRegionObjective() {
        super();
        addCondition("regionId", (task, event) -> {
            String regionId = task.getConditions().get("regionId");
            return regionId == null || regionId.isEmpty() || regionId.equals(event.getRegionId());
        });
    }

    /**
     * 获取目标名称。
     *
     * @return 目标名称
     */
    @Override
    public String getName() {
        return "enter region";
    }

    /**
     * 获取目标事件类型。
     *
     * @return 区域进入事件类型
     */
    @Override
    public Class<RegionEvent.Enter> getEventClass() {
        return RegionEvent.Enter.class;
    }

    /**
     * 区域进入事件没有取消状态，保留默认事件监听策略。
     *
     * @return 是否忽略取消事件
     */
    @Override
    public boolean ignoreCancelled() {
        return true;
    }

    /**
     * 处理玩家进入区域事件。
     *
     * @param event 区域进入事件
     */
    @Override
    public void handleEvent(RegionEvent.Enter event) {
        RPGPlayer player = (RPGPlayer) event.getPlayer();
        handlePlayerQuests(player, event);
    }

    /**
     * 区域进入目标每次只增加一次进度。
     *
     * @param questRecord 任务记录
     * @param task 任务条目
     * @param event 区域进入事件
     * @return 单次进度增量
     */
    @Override
    public Double getCount(org.qiuhua.server.module.quest.QuestRecord questRecord,
                           org.qiuhua.server.module.quest.Task task, RegionEvent.Enter event) {
        return 1.0;
    }
}
