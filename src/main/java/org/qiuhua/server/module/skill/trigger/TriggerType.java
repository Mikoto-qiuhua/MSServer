package org.qiuhua.server.module.skill.trigger;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.EventFilter;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.entity.EntityDeathEvent;
import net.minestom.server.event.entity.EntitySpawnEvent;
import net.minestom.server.event.entity.EntityTickEvent;
import net.minestom.server.event.trait.EntityEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.skill.trigger.TriggerContext;
import org.qiuhua.server.base.skill.trigger.TriggerHolder;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;

/**
 * 技能触发器类型。
 * <p>枚举即可枚举每个类型所携带的 {@link TriggerBinder}：监控哪些 Minestom 事件、如何构造
 * {@link TriggerContext}。新增触发类型时只需在此新增一个枚举常量并给出绑定行为。</p>
 */
public enum TriggerType {

    /**
     * 受到伤害时触发。
     * 上下文：caster=受伤者, trigger=攻击者, target=攻击者
     */
    ON_DAMAGE("onDamage", (root, dispatch) -> {
        EventNode<EntityEvent> node = entityNode("onDamage");
        node.addListener(CombatDamageCalculateEvent.End.class, event -> {
            if (event.isCancelled() || event.getDamage() <= 0) {
                return;
            }
            Entity self = event.getEntity();
            Entity attacker = event.getCombatData().getAttacker();
            dispatch.dispatch(TriggerType.ON_DAMAGE, TriggerContext.builder()
                    .caster(self)
                    .trigger(attacker)
                    .targets(attacker == null ? List.of(self) : List.of(attacker))
                    .event(event)
                    .build());
        });
        root.addChild(node);
    }),

    /**
     * 实体死亡时触发。
     * 上下文：caster=死亡者, trigger=击杀者, target=击杀者
     */
    ON_DEATH("onDeath", (root, dispatch) -> {
        EventNode<EntityEvent> node = entityNode("onDeath");
        node.addListener(EntityDeathEvent.class, event -> {
            Entity self = event.getEntity();
            Entity killer = attackerOf(self);
            dispatch.dispatch(TriggerType.ON_DEATH, TriggerContext.builder()
                    .caster(self)
                    .trigger(killer)
                    .targets(killer == null ? List.of(self) : List.of(killer))
                    .event(event)
                    .build());
        });
        root.addChild(node);
    }),

    /**
     * 击杀目标时触发。
     * 上下文：caster=击杀者, trigger=死亡者, target=死亡者
     */
    ON_KILL("onKill", (root, dispatch) -> {
        EventNode<EntityEvent> node = entityNode("onKill");
        node.addListener(EntityDeathEvent.class, event -> {
            Entity self = event.getEntity();
            Entity killer = attackerOf(self);
            dispatch.dispatch(TriggerType.ON_KILL, TriggerContext.builder()
                    .caster(killer)
                    .trigger(self)
                    .targets(List.of(self))
                    .event(event)
                    .build());
        });
        root.addChild(node);
    }),

    /**
     * 实体生成时触发。
     * 上下文：caster=自身, trigger=自身, target=自身
     */
    ON_SPAWN("onSpawn", (root, dispatch) -> {
        EventNode<EntityEvent> node = entityNode("onSpawn");
        node.addListener(EntitySpawnEvent.class, event -> {
            Entity self = event.getEntity();
            dispatch.dispatch(TriggerType.ON_SPAWN, TriggerContext.builder()
                    .caster(self)
                    .trigger(self)
                    .targets(List.of(self))
                    .event(event)
                    .build());
        });
        root.addChild(node);
    }),

    /**
     * 造成伤害时触发。
     * 上下文：caster=攻击者, trigger=受伤者, target=受伤者
     */
    ON_ATTACK("onAttack", (root, dispatch) -> {
        EventNode<EntityEvent> node = entityNode("onAttack");
        node.addListener(CombatDamageCalculateEvent.End.class, event -> {
            if (event.isCancelled() || event.getDamage() <= 0) {
                return;
            }
            Entity attacker = event.getCombatData().getAttacker();
            if (attacker == null) {
                return;
            }
            Entity self = event.getEntity();
            dispatch.dispatch(TriggerType.ON_ATTACK, TriggerContext.builder()
                    .caster(attacker)
                    .trigger(self)
                    .targets(List.of(self))
                    .event(event)
                    .build());
        });
        root.addChild(node);
    }),

    /**
     * 每 N tick 触发（周期性）。
     * 上下文：caster=自身, trigger=自身, target=自身
     */
    ON_TICK("onTick", (root, dispatch) -> {
        EventNode<EntityEvent> node = entityNode("onTick");
        node.addListener(EntityTickEvent.class, event -> {
            Entity self = event.getEntity();
            dispatch.dispatch(TriggerType.ON_TICK, TriggerContext.builder()
                    .caster(self)
                    .trigger(self)
                    .targets(List.of(self))
                    .event(event)
                    .build());
        });
        root.addChild(node);
    });

    private final String name;

    private final TriggerBinder binder;

    TriggerType(@NotNull String name, @NotNull TriggerBinder binder) {
        this.name = name;
        this.binder = binder;
    }

    public TriggerBinder getBinder() {
        return binder;
    }

    /**
     * 解析触发器类型名。
     *
     * @param name 触发类型名
     * @return 匹配的触发器类型；未匹配返回 {@code null}
     */
    @Nullable
    public static TriggerType parse(String name) {
        if (name == null) {
            return null;
        }
        for (TriggerType type : values()) {
            if (type.name.equals(name) || type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        MSLogger.warn("未知的触发器类型 {}", name);
        return null;
    }

    /**
     * 创建一个仅处理实现了 {@link TriggerHolder} 的实体的实体事件节点。
     */
    private static EventNode<EntityEvent> entityNode(String key) {
        return EventNode.type(key, EventFilter.ENTITY,
                (event, entity) -> entity instanceof TriggerHolder);
    }

    /**
     * 取出实体的最近一次攻击者；无伤害来源时回退为实体自身。
     */
    @NotNull
    private static Entity attackerOf(Entity entity) {
        if (entity instanceof LivingEntity living) {
            Damage damage = living.getLastDamageSource();
            if (damage != null && damage.getAttacker() != null) {
                return damage.getAttacker();
            }
        }
        return entity;
    }
}