package org.qiuhua.server.base.trigger.listener;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.Event;
import net.minestom.server.event.entity.EntityDeathEvent;
import net.minestom.server.event.entity.EntitySpawnEvent;
import net.minestom.server.event.entity.EntityTickEvent;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.base.trigger.ITriggerProfile;
import org.qiuhua.server.base.trigger.TriggerType;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.enchantment.event.EnchantmentLevelChangeEvent;
import org.qiuhua.server.module.skill.event.CastSkillEvent;

/**
 * 将技能、伤害、附魔和实体生命周期事件分发到实体触发器档案。
 */
public class TriggerListener extends AbstractListener {

    /**
     * 分发成功进入监听阶段的技能释放前事件。
     *
     * @param event 技能释放前事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onCastSkillPreEvent(CastSkillEvent.Pre event) {
        if (event.isCancelled()) {
            return;
        }
        fire(event.getEntity(), TriggerType.SKILL_CAST_PRE, event);
    }

    /**
     * 分发技能执行已经启动后的事件。
     *
     * @param event 技能释放后事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onCastSkillPostEvent(CastSkillEvent.Post event) {
        if (event.isCancelled()) {
            return;
        }
        fire(event.getEntity(), TriggerType.SKILL_CAST_POST, event);
    }

    /**
     * 在伤害公式执行前分发攻击者的计算开始事件和受击实体的受击开始事件。
     *
     * @param event 伤害计算开始事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onDamageCalculateStartEvent(CombatDamageCalculateEvent.Start event) {
        if (event.isCancelled()) {
            return;
        }
        fire(event.getCombatData().getAttacker(), TriggerType.DAMAGE_CALCULATE_START, event);
        if (event.isCancelled()) {
            return;
        }
        fire(event.getEntity(), TriggerType.DAMAGE_TAKEN_START, event);
    }

    /**
     * 先分发攻击者的计算结束事件，再分发受击实体的受击结束事件。
     *
     * @param event 伤害计算结束事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onDamageCalculateEndEvent(CombatDamageCalculateEvent.End event) {
        if (event.isCancelled() || event.getDamage() <= 0) {
            return;
        }
        fire(event.getCombatData().getAttacker(), TriggerType.DAMAGE_CALCULATE_END, event);
        if (event.isCancelled() || event.getDamage() <= 0) {
            return;
        }
        fire(event.getEntity(), TriggerType.DAMAGE_TAKEN_END, event);
    }

    /**
     * 在附魔等级状态更新后分发事件；等级为 0 表示该附魔已移除。
     *
     * @param event 附魔等级变化事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onEnchantmentLevelChangeEvent(EnchantmentLevelChangeEvent event) {
        fire(event.getEntity(), TriggerType.ENCHANTMENT_LEVEL_CHANGE, event);
    }

    /**
     * 分发实体生成事件。
     *
     * @param event 实体生成事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onEntitySpawnEvent(EntitySpawnEvent event) {
        fire(event.getEntity(), TriggerType.ENTITY_SPAWN, event);
    }

    /**
     * 分发实体周期事件；具体执行间隔由触发器技能配置决定。
     *
     * @param event 实体 tick 事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onEntityTickEvent(EntityTickEvent event) {
        fire(event.getEntity(), TriggerType.ENTITY_TICK, event);
    }

    /**
     * 分发死亡实体和击杀者的生命周期事件。
     *
     * @param event 实体死亡事件
     */
    @EventListener(priority = EventPriority.NORMAL)
    public void onEntityDeathEvent(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        fire(entity, TriggerType.ENTITY_DEATH, event);
        fire(getKiller(entity), TriggerType.ENTITY_KILL, event);
    }

    private void fire(Entity entity, TriggerType type, Event event) {
        if (entity instanceof ITriggerProfile triggerProfile) {
            triggerProfile.getTriggerProfile().<Event>get(type).trigger(event);
        }
    }

    private Entity getKiller(Entity entity) {
        if (entity instanceof LivingEntity livingEntity) {
            Damage damage = livingEntity.getLastDamageSource();
            if (damage != null) {
                return damage.getAttacker();
            }
        }
        return entity;
    }

}
