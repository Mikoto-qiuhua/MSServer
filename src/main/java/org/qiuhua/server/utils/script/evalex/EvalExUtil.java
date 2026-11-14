package org.qiuhua.server.utils.script.evalex;

import com.ezylang.evalex.EvaluationException;
import com.ezylang.evalex.Expression;
import com.ezylang.evalex.config.ExpressionConfiguration;
import com.ezylang.evalex.data.EvaluationValue;
import com.ezylang.evalex.parser.ParseException;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.evalex.function.RandIntFunction;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class EvalExUtil {

    public static final ExpressionConfiguration CONFIGURATION = ExpressionConfiguration.defaultConfiguration()
            .withAdditionalFunctions(
                            Map.entry(
                                    "RAND_INT", new RandIntFunction()
                            )

                    );

    private static final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    /**
     * 计算表达式并返回原始求值结果。
     * 公式为空、变量缺失或求值失败时返回 {@link EvaluationValue#NULL_VALUE}，由调用方决定默认值。
     *
     * @param formula 表达式文本
     * @param variables 表达式变量，可为空
     * @return 原始求值结果
     */
    public static EvaluationValue evalEvalEx(String formula, Map<String, Object> variables) {
        if (formula == null || formula.isEmpty()) {
            return EvaluationValue.NULL_VALUE;
        }
        Expression expr = expressionCache.computeIfAbsent(formula, f -> new Expression(f, CONFIGURATION));
        try {
            Map<String, Object> values = filterUsedValues(expr, variables);
            if (values.containsValue(null)) {
                return EvaluationValue.NULL_VALUE;
            }
            return expr.copy().withValues(values).evaluate();
        } catch (EvaluationException | ParseException | RuntimeException e) {
            MSLogger.error("计算错误 {}", e, formula);
            return EvaluationValue.NULL_VALUE;
        }
    }

    /**
     * 筛选表达式实际引用的变量。
     * <p>
     * EvalEx 的 {@code withValues} 会转换传入 Map 中的每一项，即使表达式没有引用该项；
     * 运行时上下文可能包含光环、事件等 EvalEx 不支持的自定义对象，因此不能直接传入完整变量表。
     * </p>
     *
     * @param expression 已创建的表达式
     * @param variables 变量表，可为空
     * @return 当前表达式引用的变量
     * @throws ParseException 表达式无法解析时抛出
     */
    public static Map<String, Object> filterUsedValues(Expression expression, Map<String, Object> variables)
            throws ParseException {
        if (variables == null || variables.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<String> usedVariables = expression.getUsedVariables();
        if (usedVariables.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> values = new HashMap<>();
        variables.forEach((key, value) -> {
            if (usedVariables.contains(key)) {
                values.put(key, value);
            }
        });
        return values;
    }

}
