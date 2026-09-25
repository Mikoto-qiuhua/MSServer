package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.buff.BuffManager;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

import java.util.Arrays;
import java.util.List;

/**
 * 属性Buff技能机制：将配置的属性Buff挂载到实体目标。
 *
 * <p>{@code duration}、{@code attributes} 和 {@code interval} 在目标执行时解析占位符；
 * 属性字符串解析完成后再按逗号拆分为属性列表。</p>
 */
public class AttributeBuffMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * Buff标识，作为目标身上的叠加键。
     */
    @ConfigField(value = "buffId")
    @Getter
    @Setter
    @Accessors(chain = true)
    private String buffId = "";

    /**
     * Buff持续时间，单位为tick，支持占位符。
     */
    @ConfigField(value = "dur", defaultValue = "200")
    @Getter
    @Setter
    @Accessors(chain = true)
    private String duration = "200";

    /**
     * 属性配置字符串，多个属性使用逗号分隔，支持占位符。
     */
    @ConfigField(value = "attributes")
    @Getter
    @Setter
    @Accessors(chain = true)
    private String attributes = "";

    /**
     * Buff最大层数。
     */
    @ConfigField(value = "maxStacks", defaultValue = "1")
    @Getter
    @Setter
    @Accessors(chain = true)
    private int maxStacks = 1;

    /**
     * 叠加Buff后是否刷新持续时间。
     */
    @ConfigField(value = "refreshDuration", defaultValue = "true")
    @Getter
    @Setter
    @Accessors(chain = true)
    private boolean refreshDuration = true;

    /**
     * 是否将Buff持久化。
     */
    @ConfigField(value = "persist", defaultValue = "false")
    @Getter
    @Setter
    @Accessors(chain = true)
    private boolean persist = false;

    private PlaceholderInt durationPlaceholder;
    private PlaceholderString attributesPlaceholder;

    /**
     * 初始化运行时占位符。
     *
     * @param config 当前技能行配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        durationPlaceholder = PlaceholderManager.intValue(duration, 200);
        attributesPlaceholder = PlaceholderManager.string(attributes, "");
    }

    /**
     * 当整个技能被取消时调用。
     *
     * @param execution 被取消的技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 将属性Buff挂载到实体目标。
     *
     * @param execution 当前技能执行实例
     * @param entity 实体目标
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        if (buffId == null || buffId.isBlank()) {
            return;
        }

        SkillMetadata metadata = execution.getMetadata();
        List<String> resolvedAttributes = splitAttributes(attributesPlaceholder.get(metadata, entity));
        if (resolvedAttributes.isEmpty()) {
            return;
        }

        int resolvedDuration = durationPlaceholder.get(metadata, entity);

        int resolvedMaxStacks = maxStacks;

        BuffManager.addAttributeBuff(entity, buffId.trim(), resolvedDuration, resolvedAttributes,
                resolvedMaxStacks, 1, refreshDuration, persist);
    }

    /**
     * 将解析后的属性字符串按逗号拆分。
     *
     * @param resolvedAttributes 已完成占位符解析的属性字符串
     * @return 属性列表
     */
    private List<String> splitAttributes(String resolvedAttributes) {
        if (resolvedAttributes == null || resolvedAttributes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(resolvedAttributes.split(",", -1))
                .map(String::trim)
                .filter(attribute -> !attribute.isEmpty())
                .toList();
    }
}
