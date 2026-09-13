package org.qiuhua.server.module.skill.config;

import org.qiuhua.server.base.skill.ISkillMechanic;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.base.skill.condition.ICondition;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 技能组解析器
 * <p>
 * 从 YAML 配置的 Skills 列表解析生成 SkillGroup 实例。
 * 将单行技能文本解析为 SkillConfig，再通过 SkillMechanicFactory 构建机制列表。
 * 同时解析技能组条件（Conditions、TargetConditions、TriggerConditions）、
 * Cancel 技能列表和 Fail 技能列表。
 * 单行条件已内嵌在 AbstractSkillMechanic 中，无需 SkillGroupParser 单独处理。
 * </p>
 */
public final class SkillGroupParser {

    /**
     * 私有构造函数，工具类禁止实例化
     */
    private SkillGroupParser() {
    }

    /**
     * 从 YAML 配置解析技能组
     *
     * @param skillId 技能ID
     * @param config  YAML 配置节点
     * @return 解析后的 SkillGroup，失败返回 null
     */
    public static SkillGroup parse(String skillId, ConfigurationSection config) {
        // 读取 Skills 列表
        List<String> skillLines = config.getStringList("Skills");
        if (skillLines == null || skillLines.isEmpty()) {
            MSLogger.warn("技能 {} 的 Skills 列表为空", skillId);
            return null;
        }

        // 技能耗蓝
        PlaceholderDouble magic = PlaceholderManager.doubleValue(config.getString("Magic", "0"), 0);

        // 技能冷却
        PlaceholderDouble cooldown = PlaceholderManager.doubleValue(config.getString("Cooldown", "0"), 0);

        // 是否启用了全局冷却
        boolean offGCd = config.getBoolean("GlobalCooldown", false);

        ConditionExpression casterConditions;
        ConditionExpression targetConditions;
        ConditionExpression triggerConditions;
        try {
            casterConditions = ConditionFactory.buildExpression(config.getString("Conditions", ""));
            targetConditions = ConditionFactory.buildExpression(config.getString("TargetConditions", ""));
            triggerConditions = ConditionFactory.buildExpression(config.getString("TriggerConditions", ""));
        } catch (IllegalArgumentException exception) {
            MSLogger.warn("技能 {} 的条件表达式无效: {}", skillId, exception.getMessage());
            return null;
        }


        // 解析 Cancel 技能列表（技能被取消时执行）
        List<ISkillMechanic> cancelMechanics = parseMechanicList(config.getStringList("Cancel"));

        // 解析 Fail 技能列表（技能组条件不通过时执行）
        List<ISkillMechanic> failMechanics = parseMechanicList(config.getStringList("Fail"));

        // 解析每一行技能文本
        List<SkillConfig> skillConfigs = new ArrayList<>();
        for (String line : skillLines) {
            SkillConfig skillConfig = SkillLineParser.parse(line);
            if (skillConfig != null) {
                skillConfigs.add(skillConfig);
            }
        }

        if (skillConfigs.isEmpty()) {
            MSLogger.warn("技能 {} 没有解析到任何有效的技能行", skillId);
            return null;
        }

        // 构建技能机制列表（条件已内嵌在 AbstractSkillMechanic 中，无需单独维护）
        List<ISkillMechanic> mechanics = new ArrayList<>();

        for (SkillConfig skillConfig : skillConfigs) {
            ISkillMechanic mechanic = SkillMechanicFactory.buildMechanic(skillConfig);
            if (mechanic != null) {
                mechanics.add(mechanic);
            }
        }

        if (mechanics.isEmpty()) {
            MSLogger.warn("技能 {} 没有构建出任何有效的技能机制", skillId);
            return null;
        }

        return new SkillGroup(skillId, mechanics)
                .setConditionExpression(casterConditions)
                .setTargetConditionExpression(targetConditions)
                .setTriggerConditionExpression(triggerConditions)
                .setCancelMechanics(cancelMechanics)
                .setFailMechanics(failMechanics)
                .setMagic(magic)
                .setCooldown(cooldown)
                .setOffGCd(offGCd);
    }

    /**
     * 解析技能机制列表（用于 Cancel 和 Fail 配置）
     * <p>
     * 将 YAML 中的字符串列表解析为 ISkillMechanic 列表。
     * 与 Skills 列表的解析方式一致，但返回的是机制实例而非 SkillConfig。
     * </p>
     *
     * @param lines 技能文本行列表，可为 null 或空
     * @return 技能机制实例列表
     */
    private static List<ISkillMechanic> parseMechanicList(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return Collections.emptyList();
        }

        List<ISkillMechanic> result = new ArrayList<>();
        for (String line : lines) {
            ISkillMechanic mechanic = SkillLineParser.parseToMechanic(line);
            if (mechanic != null) {
                result.add(mechanic);
            }
        }
        return result;
    }
}
