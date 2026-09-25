package org.qiuhua.server.module.placeholder;

import java.util.Map;

import com.ezylang.evalex.EvaluationException;
import com.ezylang.evalex.Expression;
import com.ezylang.evalex.parser.ParseException;
import net.minestom.server.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.placeholder.IPlaceholder;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.evalex.EvalExUtil;

/**
 * 预编译的双精度数值占位符配置。
 */
public class PlaceholderDouble implements IPlaceholder<Double> {

    private final String raw;
    private final double defaultValue;
    private final Double staticValue;

    private PlaceholderDouble(String raw, double defaultValue, Double staticValue) {
        this.raw = raw;
        this.defaultValue = defaultValue;
        this.staticValue = staticValue;
    }

    /**
     * 预编译双精度数值配置。
     *
     * @param raw 原始配置
     * @param defaultValue 默认值
     * @return 预编译对象
     */
    public static PlaceholderDouble of(String raw, double defaultValue) {
        try {
            return new PlaceholderDouble(raw, defaultValue, Double.parseDouble(raw));
        } catch (NumberFormatException e) {
            return new PlaceholderDouble(raw, defaultValue, null);
        }
    }

    /**
     * 使用施法者、目标和变量求取数值。
     *
     * @param caster 施法者，可为空
     * @param target 当前目标，可为空
     * @param variables 变量
     * @return 求值结果
     */
    @Override
    public Double get(@Nullable Entity caster, @Nullable Entity target, Map<String, Object> variables) {
        if (staticValue != null) {
            return staticValue;
        }
        try {
            String expression = PlaceholderManager.parse(caster, target, variables, raw);
            if (expression.contains("<") || expression.contains(">")) {
                MSLogger.warn("占位符表达式未完全解析: {}", raw);
                return defaultValue;
            }
            Expression evaluator = new Expression(expression);
            return evaluator.withValues(EvalExUtil.filterUsedValues(evaluator, variables))
                    .evaluate().getNumberValue().doubleValue();
        } catch (EvaluationException | ParseException | RuntimeException e) {
            MSLogger.error("占位符数值表达式无效: {}", e, raw);
            return defaultValue;
        }
    }

    /**
     * 使用技能元数据和当前目标求取数值。
     *
     * @param metadata 技能元数据
     * @param target 当前目标，可为空
     * @return 求值结果
     */
    @Override
    public Double get(SkillMetadata metadata, @Nullable Entity target) {
        return IPlaceholder.super.get(metadata, target);
    }

    /**
     * 判断数值是否为静态值。
     *
     * @return 可直接转换为双精度数时为 true
     */
    @Override
    public boolean isStatic() {
        return staticValue != null;
    }

    /**
     * 序列化为原始配置文本。
     *
     * @return 原始配置文本
     */
    @Override
    public String serialize() {
        return raw;
    }
}
