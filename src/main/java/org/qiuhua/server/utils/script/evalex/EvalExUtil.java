package org.qiuhua.server.utils.script.evalex;

import com.ezylang.evalex.EvaluationException;
import com.ezylang.evalex.Expression;
import com.ezylang.evalex.config.ExpressionConfiguration;
import com.ezylang.evalex.parser.ParseException;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EvalExUtil {

    private static final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    public static double evalEvalEx(String formula, Map<String, Object> variables) {
        if (formula == null || formula.isEmpty()) return 0.0;
        Expression expr = expressionCache.computeIfAbsent(formula, Expression::new);
        try {
            return expr.withValues(variables).evaluate().getNumberValue().doubleValue();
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
}