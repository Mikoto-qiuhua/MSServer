package org.qiuhua.server.module.skill.condition;

import com.ezylang.evalex.Expression;
import lombok.Getter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 技能条件使用的数值比较和范围解析器。
 */
public final class NumericConditionValue {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)");
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("<[^<>]+>");

    /**
     * -- GETTER --
     *  获取规范化后的比较符。
     *
     * @return 比较符
     */
    @Getter
    private final String operator;
    private final PlaceholderDouble value;
    private final PlaceholderDouble lowerBound;
    private final PlaceholderDouble upperBound;
    private final boolean range;
    /**
     * -- GETTER --
     *  判断表达式是否有效。
     *
     * @return 有效时为 true
     */
    @Getter
    private final boolean valid;
    private final AtomicBoolean invalidRangeLogged = new AtomicBoolean();

    private NumericConditionValue(String operator, PlaceholderDouble value, PlaceholderDouble lowerBound,
                                  PlaceholderDouble upperBound, boolean range, boolean valid) {
        this.operator = operator;
        this.value = value;
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.range = range;
        this.valid = valid;
    }

    /**
     * 解析数值条件表达式。
     *
     * @param expression 原始数值表达式
     * @param defaultOperator 未写比较符时使用的比较符
     * @return 解析结果
     */
    public static NumericConditionValue parse(String expression, String defaultOperator) {
        String raw = expression == null ? "" : expression.trim();
        String operator = extractOperator(raw);
        String valueExpression = operator == null ? raw : raw.substring(operator.length()).trim();
        if (valueExpression.isEmpty()) {
            return invalid(operator == null ? defaultOperator : operator);
        }

        int rangeDelimiter = findRangeDelimiter(valueExpression);
        if (rangeDelimiter >= 0) {
            if (operator != null) {
                return invalid(operator);
            }
            String lower = valueExpression.substring(0, rangeDelimiter).trim();
            String upper = valueExpression.substring(rangeDelimiter + 2).trim();
            if (!isValidNumberExpression(lower) || !isValidNumberExpression(upper)) {
                return invalid(defaultOperator);
            }
            if (isStaticNumber(lower) && isStaticNumber(upper)
                    && Double.parseDouble(lower) > Double.parseDouble(upper)) {
                return invalid(defaultOperator);
            }
            return new NumericConditionValue(defaultOperator, null,
                    PlaceholderManager.doubleValue(lower, Double.NaN),
                    PlaceholderManager.doubleValue(upper, Double.NaN), true, true);
        }

        if (!isValidNumberExpression(valueExpression)) {
            return invalid(operator == null ? defaultOperator : operator);
        }
        return new NumericConditionValue(operator == null ? defaultOperator : operator,
                PlaceholderManager.doubleValue(valueExpression, Double.NaN), null, null, false, true);
    }

    /**
     * 对当前实体数值执行比较。
     *
     * @param actual 当前实际值
     * @param metadata 技能元数据
     * @param entity 当前实体
     * @return 是否满足条件
     */
    public boolean matches(double actual, SkillMetadata metadata, Entity entity) {
        if (!valid || !Double.isFinite(actual)) {
            return false;
        }
        if (range) {
            double lower = resolve(lowerBound, metadata, entity);
            double upper = resolve(upperBound, metadata, entity);
            if (!Double.isFinite(lower) || !Double.isFinite(upper)) {
                return false;
            }
            if (lower > upper) {
                logInvalidRange(lower, upper);
                return false;
            }
            return actual >= lower && actual <= upper;
        }
        double threshold = resolve(value, metadata, entity);
        if (!Double.isFinite(threshold)) {
            return false;
        }
        return switch (operator) {
            case ">=" -> actual >= threshold;
            case "<=" -> actual <= threshold;
            case ">" -> actual > threshold;
            case "<" -> actual < threshold;
            case "=", "==" -> actual == threshold;
            case "!=" -> actual != threshold;
            default -> false;
        };
    }

    private void logInvalidRange(double lower, double upper) {
        if (invalidRangeLogged.compareAndSet(false, true)) {
            MSLogger.warn("技能条件范围下界大于上界: {}to{}", lowerBound.serialize(), upperBound.serialize());
        }
    }

    private static NumericConditionValue invalid(String operator) {
        return new NumericConditionValue(operator, null, null, null, false, false);
    }

    private static String extractOperator(String expression) {
        if (expression.startsWith(">=") || expression.startsWith("<=")
                || expression.startsWith("==") || expression.startsWith("!=")) {
            return expression.substring(0, 2);
        }
        if (expression.startsWith(">") || expression.startsWith("=")) {
            return expression.substring(0, 1);
        }
        if (expression.startsWith("<") && !startsWithPlaceholder(expression)) {
            return "<";
        }
        return null;
    }

    private static int findRangeDelimiter(String expression) {
        boolean inPlaceholder = false;
        for (int index = 0; index < expression.length() - 1; index++) {
            char character = expression.charAt(index);
            if (character == '<') {
                inPlaceholder = true;
                continue;
            }
            if (character == '>' && inPlaceholder) {
                inPlaceholder = false;
                continue;
            }
            if (inPlaceholder) {
                continue;
            }
            if (!expression.regionMatches(true, index, "to", 0, 2)) {
                continue;
            }
            String lower = expression.substring(0, index).trim();
            String upper = expression.substring(index + 2).trim();
            if (isValidNumberExpression(lower) && isValidNumberExpression(upper)) {
                return index;
            }
        }
        return -1;
    }

    private static boolean startsWithPlaceholder(String expression) {
        return expression.length() > 1 && Character.isLetter(expression.charAt(1));
    }

    private static boolean isValidNumberExpression(String expression) {
        if (expression.isEmpty()) {
            return false;
        }
        String normalized = PLACEHOLDER_PATTERN.matcher(expression).replaceAll("0");
        if (!normalized.matches("[0-9+\\-*/().\\s]+")) {
            return false;
        }
        try {
            new Expression(normalized);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static boolean isStaticNumber(String expression) {
        return NUMBER_PATTERN.matcher(expression).matches();
    }

    private static double resolve(PlaceholderDouble placeholder, SkillMetadata metadata, Entity entity) {
        if (metadata == null) {
            return placeholder.get(null, entity, java.util.Collections.emptyMap());
        }
        return placeholder.get(metadata, entity);
    }

}
