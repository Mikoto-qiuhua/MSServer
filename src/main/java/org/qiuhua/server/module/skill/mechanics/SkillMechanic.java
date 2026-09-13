package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ISkillMechanic;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.config.SkillLineParser;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;

/**
 * 释放技能组机制。
 * <p>
 * 与其他逐目标机制不同，本机制将选择器选出的全部目标一次性传入内层技能组。
 * 参数 {@code skill} 支持已命名技能组 ID，或以 {@code [ - ... ]} 包裹的行内技能列表。
 * 行内技能组仅保存在当前机制对象中，不注册至全局技能组映射。
 * </p>
 */
public class SkillMechanic extends AbstractSkillMechanic<ISelector> {

    /**
     * 要释放的命名技能组 ID。
     */
    @ConfigField(value = "skill", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String skillId = "";

    /**
     * 当前机制专属的行内技能组。
     */
    private SkillGroup inlineSkillGroup;


    @Override
    public void init(SkillConfig config) {
        super.init(config);
        String skillValue = skillId.trim();
        if (skillValue.isEmpty()) {
            throw new IllegalArgumentException("技能机制缺少 skill 参数");
        }
        List<ISkillMechanic> inlineMechanics = SkillLineParser.parseInlineMechanics(skillValue);
        if (inlineMechanics != null) {
            inlineSkillGroup = new SkillGroup("<inline>", inlineMechanics);
            skillId = "";
        } else if (skillValue.startsWith("[") || skillValue.endsWith("]")) {
            throw new IllegalArgumentException("行内技能列表格式错误: " + skillValue);
        }
    }

    /**
     * 执行命名或行内的内层技能组。
     *
     * @param execution 当前技能执行实例
     */
    @Override
    protected void executeTargets(SkillExecution execution) {
        // 这里保留批量语义，将本轮完整目标集合一次性传给内层技能组。
        if (!checkConditions(execution.getMetadata().getCaster(), execution.getMetadata())) {
            return;
        }
        SkillGroup skillGroup = inlineSkillGroup;
        if (skillGroup == null) {
            skillGroup = SkillManager.skillGroupMap.get(skillId);
        }
        if (skillGroup == null) {
            MSLogger.warn("技能机制引用了不存在的技能组: {}", skillId);
            return;
        }

        SkillMetadata parentMeta = execution.getMetadata();
        List<Entity> entityTargets = selectEntityTargets(execution);
        List<Pos> posTargets = selectPosTargets(execution);

        SkillMetadata innerMeta = new SkillMetadata(parentMeta);
        innerMeta.setTargets(entityTargets);
        innerMeta.setPoss(posTargets);
        skillGroup.execute(innerMeta);
    }

    /**
     * 当整个技能被取消时调用。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
        // 内层技能组有独立的生命周期，无需额外处理。
    }

}
