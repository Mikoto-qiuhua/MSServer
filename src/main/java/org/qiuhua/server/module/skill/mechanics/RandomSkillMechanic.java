package org.qiuhua.server.module.skill.mechanics;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;

/**
 * 从多个技能组中随机选择一个并执行。
 * <p>
 * {@code skill} 参数支持逗号分隔的技能组 ID；每项可以只填写技能组 ID，
 * 也可以在技能组 ID 后填写正数权重。所有项都不带权重时均匀随机，所有项都带权重时按权重随机。
 * </p>
 */
public class RandomSkillMechanic extends AbstractSkillMechanic<ISelector> {

    /**
     * 随机候选技能组列表，使用逗号分隔；每项可追加正数权重。
     */
    @ConfigField(value = "skill", defaultValue = "")
    @Getter @Setter
    @Accessors(chain = true)
    private String skillIds = "";

    private List<SkillOption> skillOptions;
    private double totalWeight;

    /**
     * 初始化随机技能组候选列表。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        skillOptions = parseSkillOptions(skillIds);
        if (skillOptions.isEmpty()) throw new IllegalArgumentException("随机技能机制缺少有效的 skill 参数");
        boolean weighted = skillOptions.getFirst().weighted();
        if (skillOptions.stream().anyMatch(option -> option.weighted() != weighted)) {
            throw new IllegalArgumentException("随机技能机制不能混用带权重和不带权重的技能组");
        }
        totalWeight = skillOptions.stream().mapToDouble(SkillOption::weight).sum();
        if (weighted && (!Double.isFinite(totalWeight) || totalWeight <= 0.0)) {
            throw new IllegalArgumentException("随机技能机制权重总和必须为正数");
        }
    }

    /**
     * 随机选择一个技能组，并将当前完整目标集合传入该技能组。
     *
     * @param execution 当前技能执行实例
     */
    @Override
    protected void executeTargets(SkillExecution execution) {
        SkillMetadata parentMetadata = execution.getMetadata();
        if (!checkConditions(parentMetadata.getCaster(), parentMetadata)) return;
        SkillOption option = chooseOption();
        SkillGroup skillGroup = SkillManager.skillGroupMap.get(option.skillId());
        if (skillGroup == null) {
            MSLogger.warn("随机技能机制引用了不存在的技能组: {}", option.skillId());
            return;
        }

        SkillMetadata innerMetadata = new SkillMetadata(parentMetadata);
        innerMetadata.setTargets(selectEntityTargets(execution));
        innerMetadata.setPoss(selectPosTargets(execution));
        skillGroup.execute(innerMetadata);
    }

    /**
     * 当整个技能被取消时调用。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    private List<SkillOption> parseSkillOptions(String value) {
        List<SkillOption> options = new ArrayList<>();
        if (value == null) return options;
        for (String item : value.split(",")) {
            String text = item.trim();
            if (text.isEmpty()) continue;
            int separator = findWeightSeparator(text);
            if (separator < 0) {
                options.add(new SkillOption(text, 1.0, false));
                continue;
            }
            String skillId = text.substring(0, separator).trim();
            String weightText = text.substring(separator).trim();
            if (skillId.isEmpty()) continue;
            try {
                double weight = Double.parseDouble(weightText);
                if (Double.isFinite(weight) && weight > 0.0) {
                    options.add(new SkillOption(skillId, weight, true));
                }
            } catch (NumberFormatException exception) {
                MSLogger.warn("随机技能机制权重格式无效: {}", text);
            }
        }
        return List.copyOf(options);
    }

    private int findWeightSeparator(String text) {
        int separator = text.length();
        while (separator > 0 && !Character.isWhitespace(text.charAt(separator - 1))) separator--;
        if (separator == text.length()) return -1;
        String weightText = text.substring(separator).trim();
        try {
            Double.parseDouble(weightText);
            return separator;
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private SkillOption chooseOption() {
        if (!skillOptions.getFirst().weighted()) {
            return skillOptions.get(random.nextInt(skillOptions.size()));
        }
        double value = random.nextDouble() * totalWeight;
        double accumulated = 0.0;
        for (SkillOption option : skillOptions) {
            accumulated += option.weight();
            if (value < accumulated) return option;
        }
        return skillOptions.getLast();
    }

    private record SkillOption(String skillId, double weight, boolean weighted) {
    }
}
