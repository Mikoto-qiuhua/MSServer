package org.qiuhua.server.module.skill.trigger;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.Event;
import net.minestom.server.event.entity.EntityDeathEvent;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.skill.ISkillMechanic;
import org.qiuhua.server.base.trigger.TriggerRegistry;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.skill.config.SkillLineParser;
import org.qiuhua.server.module.skill.config.TriggerSkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;
import java.util.UUID;

/**
 * 单个实体持有的触发器技能运行时数据。
 */
public class TriggerSkillData {

    /**
     * 持有触发器的实体。
     */
    private final Entity entity;

    /**
     * 触发器配置。
     */
    @Getter
    private final TriggerSkillConfig config;

    /**
     * 已解析的单行技能机制。
     */
    private final ISkillMechanic mechanic;

    /**
     * 上次周期执行时的实体存活 tick。
     */
    private long lastTick = Long.MIN_VALUE;

    @Nullable
    private final TriggerRegistry.TriggerTemplate<Event> triggerTemplate;

    /**
     * 创建触发器运行时数据并解析单行技能。
     *
     * @param entity 持有触发器的实体
     * @param config 触发器配置
     */
    public TriggerSkillData(Entity entity, TriggerSkillConfig config) {
        this(entity, config, 0);
    }

    /**
     * 创建触发器运行时数据并设置同一触发类型下的执行顺序。
     *
     * @param entity 持有触发器的实体
     * @param config 触发器配置
     * @param weight 触发器权重，值越小越早执行
     */
    public TriggerSkillData(Entity entity, TriggerSkillConfig config, int weight) {
        this.entity = entity;
        this.config = config;
        this.mechanic = SkillLineParser.parseToMechanic(config.getSkillLine());
        if (mechanic == null) {
            MSLogger.warn("实体 {} 的 {} 触发器技能解析失败: {}", entity.getUuid(), config.getTriggerType(), config.getSkillLine());
            this.triggerTemplate = null;
            return;
        }
        this.triggerTemplate = new TriggerRegistry.TriggerTemplate<>(
                "skill:" + UUID.randomUUID(),
                config.getTriggerType(),
                weight,
                this::executeTrigger
        );
    }

    /**
     * 获取用于注册到实体触发器档案的回调模板。
     *
     * @return 技能解析成功时返回回调模板，否则返回 {@code null}
     */
    public @Nullable TriggerRegistry.TriggerTemplate<Event> getTriggerTemplate() {
        return triggerTemplate;
    }

    /**
     * 执行触发器技能。
     *
     * @param trigger 触发实体；无外部触发实体时传入自身
     * @param targets 初始目标
     * @param event 触发器对象
     */
    public void execute(@Nullable Entity trigger, List<Entity> targets, Event event) {
        if (mechanic == null || entity.isRemoved()) {
            return;
        }
        Entity actualTrigger = trigger == null ? entity : trigger;
        SkillMetadata metadata = new SkillMetadata(entity, actualTrigger).setTargets(targets).setEvent(event);
        executeMechanic(metadata);
    }

    private void executeTrigger(Event event) {
        switch (config.getTriggerType()) {
            case ENTITY_SPAWN, ENCHANTMENT_LEVEL_CHANGE -> execute(entity, List.of(entity), event);
            case ENTITY_TICK -> executeTick(event);
            case ENTITY_DEATH -> {
                Entity deceased = ((EntityDeathEvent) event).getEntity();
                Entity attacker = getDeathAttacker(deceased);
                execute(attacker, targets(deceased, attacker), event);
            }
            case ENTITY_KILL -> {
                Entity deceased = ((EntityDeathEvent) event).getEntity();
                execute(deceased, List.of(deceased), event);
            }
            case DAMAGE_CALCULATE_START, DAMAGE_CALCULATE_END -> {
                Entity defender = ((CombatDamageCalculateEvent) event).getEntity();
                execute(entity, targets(entity, defender), event);
            }
            case DAMAGE_TAKEN_START, DAMAGE_TAKEN_END -> {
                Entity attacker = ((CombatDamageCalculateEvent) event).getCombatData().getAttacker();
                execute(attacker, targets(entity, attacker), event);
            }
            default -> {
            }
        }
    }

    private void executeMechanic(SkillMetadata metadata) {
        if (mechanic == null || entity.isRemoved()) {
            return;
        }
        mechanic.execute(new SkillExecution(metadata, List.of(mechanic)));
    }

    private List<Entity> targets(Entity entity, @Nullable Entity relatedEntity) {
        return relatedEntity == null ? List.of(entity) : List.of(relatedEntity);
    }


    private void executeTick(@Nullable Event event) {
        long aliveTicks = entity.getAliveTicks();
        if (lastTick != Long.MIN_VALUE && aliveTicks - lastTick < config.getInterval()) {
            return;
        }
        lastTick = aliveTicks;
        execute(entity, List.of(entity), event);
    }

    private Entity getDeathAttacker(Entity deceased) {
        if (deceased instanceof LivingEntity livingEntity) {
            Damage damage = livingEntity.getLastDamageSource();
            if (damage != null) {
                return damage.getAttacker();
            }
        }
        return deceased;
    }
}
