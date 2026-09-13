package org.qiuhua.server.module.skill.mechanics.variable;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.placeholder.IPlaceholder;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 设置技能变量的机制。
 */
public class SetVarMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 匹配 caster.xxx、target.xxx、skill.xxx 格式。
     */
    private static final Pattern VAR_PATTERN = Pattern.compile("^(caster|target|skill)\\.(.+)$");

    /**
     * 变量名称。
     */
    @ConfigField(value = "var", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String var = "";

    /**
     * 变量的值。
     */
    @ConfigField(value = "val", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String value = "";

    /**
     * 变量值类型，支持字符串、整数、浮点数、双精度数和布尔值。
     */
    @ConfigField(value = "type", defaultValue = "STRING")
    @Getter @Setter @Accessors(chain = true)
    private String type = "STRING";

    private IPlaceholder<?> valuePlaceholder;

    @Override
    public void init(SkillConfig config) {
        super.init(config);
        valuePlaceholder = switch (type.trim().toUpperCase(Locale.ROOT)) {
            case "STRING" -> PlaceholderManager.string(value, "");
            case "INTEGER" -> PlaceholderManager.intValue(value, 0);
            case "FLOAT", "DOUBLE" -> PlaceholderManager.doubleValue(value, 0.0);
            case "BOOLEAN" -> PlaceholderManager.booleanValue(value, false);
            default -> {
                MSLogger.warn("变量值类型 {} 无效，按 STRING 类型处理", type);
                yield PlaceholderManager.string(value, "");
            }
        };
    }

    /**
     * 当整个技能被取消时调用。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 对实体设置变量。
     *
     * @param skillExecution 技能执行实例
     * @param entity 实体目标
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        Matcher matcher = VAR_PATTERN.matcher(var);
        if (!matcher.matches()) {
            MSLogger.warn("变量 {} 解析失败，格式不正确", var);
            return;
        }

        String type = matcher.group(1);
        String varName = matcher.group(2);
        Object typedValue = valuePlaceholder.get(skillExecution.getMetadata(), entity);
        switch (type) {
            case "caster" -> storeToCaster(skillExecution, varName, typedValue);
            case "target" -> storeToTarget(entity, varName, typedValue);
            case "skill" -> storeToSkill(skillExecution, varName, typedValue);
            default -> MSLogger.warn("变量 {} 的存储类型无效", var);
        }
    }

    private void storeToCaster(SkillExecution execution, String varName, Object value) {
        Entity entity = execution.getMetadata().getCaster();
        if (entity instanceof IMeta iMeta) {
            iMeta.getMeta().put(varName, value);
        }
    }

    private void storeToTarget(Entity target, String varName, Object value) {
        if (target instanceof IMeta iMeta) {
            iMeta.getMeta().put(varName, value);
        }
    }

    private void storeToSkill(SkillExecution execution, String varName, Object value) {
        execution.getMetadata().getMeta().put(varName, value);
    }
}
