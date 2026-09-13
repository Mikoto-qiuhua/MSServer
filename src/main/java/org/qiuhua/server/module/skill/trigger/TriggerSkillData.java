package org.qiuhua.server.module.skill.trigger;

import lombok.Getter;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.Event;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.skill.ISkillMechanic;
import org.qiuhua.server.module.skill.config.SkillLineParser;
import org.qiuhua.server.module.skill.config.TriggerSkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;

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

    /**
     * 创建触发器运行时数据并解析单行技能。
     *
     * @param entity 持有触发器的实体
     * @param config 触发器配置
     */
    public TriggerSkillData(Entity entity, TriggerSkillConfig config) {
        this.entity = entity;
        this.config = config;
        this.mechanic = SkillLineParser.parseToMechanic(config.getSkillLine());
        if (mechanic == null) {
            MSLogger.warn("实体 {} 的 {} 触发器技能解析失败: {}", entity.getUuid(),
                    config.getTriggerType(), config.getSkillLine());
        }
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
        mechanic.execute(new SkillExecution(metadata, List.of(mechanic)));
    }

    /**
     * 到达配置间隔时执行周期触发器。
     */
    public void executeTick() {
        long aliveTicks = entity.getAliveTicks();
        if (lastTick != Long.MIN_VALUE && aliveTicks - lastTick < config.getInterval()) {
            return;
        }
        lastTick = aliveTicks;
        execute(entity, List.of(entity), null);
    }
}
