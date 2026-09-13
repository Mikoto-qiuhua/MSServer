package org.qiuhua.server.module.skill.trigger.listener;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.EventFilter;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.entity.EntityDeathEvent;
import net.minestom.server.event.entity.EntitySpawnEvent;
import net.minestom.server.event.entity.EntityTickEvent;
import net.minestom.server.event.trait.EntityEvent;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.base.skill.trigger.ITriggerSkill;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.skill.trigger.TriggerSkillData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 监听实体事件并执行对应的技能触发器。
 */
public class TriggerSkillListener {

    /**
     * 仅处理实现了触发器接口的实体事件。
     */
    private static final EventNode<EntityEvent> TRIGGER_SKILL_NODE = EventNode.type(
            "trigger-skill", EventFilter.ENTITY, (event, entity) -> entity instanceof ITriggerSkill);


    /**
     * 注册触发器监听器。
     */
    public TriggerSkillListener() {
        EventListenerRegistry.NORMAL.addChild(TRIGGER_SKILL_NODE);
        TRIGGER_SKILL_NODE.addListener(CombatDamageCalculateEvent.End.class, this::onCombatDamageCalculateEndEvent);
        TRIGGER_SKILL_NODE.addListener(EntitySpawnEvent.class, this::onEntitySpawnEvent);
        TRIGGER_SKILL_NODE.addListener(EntityTickEvent.class, this::onEntityTickEvent);
        TRIGGER_SKILL_NODE.addListener(EntityDeathEvent.class, this::onEntityDeathEvent);
    }

    /**
     * 在伤害计算完成后执行受伤触发器。
     *
     * @param event 伤害计算完成事件
     */
    private void onCombatDamageCalculateEndEvent(CombatDamageCalculateEvent.End event) {
        if (event.isCancelled() || event.getDamage() <= 0) {
            return;
        }
        Entity attacker = event.getCombatData().getAttacker();
        ITriggerSkill triggerSkill = (ITriggerSkill) event.getEntity();
        List<Entity> targets = targets(event.getEntity(), attacker);
        triggerSkill.getON_DAMAGETrigger().forEach(triggerSkillData ->
                triggerSkillData.execute(attacker, targets, event));
    }

    /**
     * 在实体生成后执行生成触发器。
     *
     * @param event 实体生成事件
     */
    private void onEntitySpawnEvent(EntitySpawnEvent event) {
        Entity entity = event.getEntity();
        ITriggerSkill triggerSkill = (ITriggerSkill) entity;
        triggerSkill.getON_SPAWNTrigger().forEach(triggerSkillData ->
                triggerSkillData.execute(entity, List.of(entity), event));
    }

    /**
     * 在实体死亡后执行死亡触发器，并执行击杀者的击杀触发器。
     *
     * @param event 实体死亡事件
     */
    private void onEntityDeathEvent(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        Entity killer;
        Damage damage = ((LivingEntity) entity).getLastDamageSource();
        if(damage != null){
            killer = damage.getAttacker();
        }else {
            killer = entity;
        }
        //死亡者执行死亡
        if(entity instanceof ITriggerSkill triggerSkill) {
            triggerSkill.getON_DEATHTrigger().forEach(triggerSkillData ->
                    triggerSkillData.execute(killer, targets(entity, killer), event));
        }

        //击杀者触发击杀
        if(killer instanceof ITriggerSkill killerTriggerSkill) {
            killerTriggerSkill.getON_KILLTrigger().forEach(triggerSkillData ->
                    triggerSkillData.execute(entity, List.of(entity), event));
        }
    }

    /**
     * 在实体 tick 时执行周期触发器。
     *
     * @param event 实体 tick 事件
     */
    private void onEntityTickEvent(EntityTickEvent event) {
        ITriggerSkill triggerSkill = (ITriggerSkill) event.getEntity();
        triggerSkill.getON_TICKTrigger().forEach(TriggerSkillData::executeTick);
    }

    /**
     * 构建触发器的默认目标列表。
     *
     * @param entity 持有触发器的实体
     * @param relatedEntity 与本次事件关联的实体
     * @return 目标实体列表
     */
    private List<Entity> targets(Entity entity, Entity relatedEntity) {
        return relatedEntity == null ? List.of(entity) : List.of(relatedEntity);
    }
}
