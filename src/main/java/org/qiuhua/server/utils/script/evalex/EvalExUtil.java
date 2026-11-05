package org.qiuhua.server.utils.script.evalex;

import com.ezylang.evalex.EvaluationException;
import com.ezylang.evalex.Expression;
import com.ezylang.evalex.config.ExpressionConfiguration;
import com.ezylang.evalex.parser.ParseException;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class EvalExUtil {

    private static final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    public static double evalEvalEx(String formula, Map<String, Object> variables) {
        if (formula == null || formula.isEmpty()) return 0.0;
        Expression expr = expressionCache.computeIfAbsent(formula, Expression::new);
        try {
            return expr.withValues(filterUsedValues(expr, variables)).evaluate().getNumberValue().doubleValue();
        } catch (EvaluationException | ParseException e) {
            MSLogger.error("计算错误 {}", e, formula);
            return 0.0;
        }
    }

    public static double evalEvalEx(String formula, EvalExContext context) {
        if (formula == null || formula.isEmpty()) return 0.0;
        ExpressionConfiguration config = ExpressionConfiguration.builder()
                .dataAccessorSupplier(() -> context)
                .build();
        Expression expr = new Expression(formula, config);
        try {
            return expr.evaluate().getNumberValue().doubleValue();
        } catch (EvaluationException | ParseException e) {
            MSLogger.error("计算错误 {}", e, formula);
            return 0.0;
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