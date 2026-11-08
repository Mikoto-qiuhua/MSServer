package org.qiuhua.server.utils.script.evalex.function;

import com.ezylang.evalex.EvaluationException;
import com.ezylang.evalex.Expression;
import com.ezylang.evalex.data.EvaluationValue;
import com.ezylang.evalex.functions.AbstractFunction;
import com.ezylang.evalex.functions.FunctionParameter;
import com.ezylang.evalex.parser.Token;

import java.math.BigDecimal;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

@FunctionParameter(name = "min")
@FunctionParameter(name = "max")
public class RandIntFunction extends AbstractFunction {

    private static final Random random = ThreadLocalRandom.current();

    /**
     * Performs the function logic and returns an evaluation result.
     *
     * @param expression      The expression, where this function is executed. Can be used to access the
     *                        expression configuration.
     * @param functionToken   The function token from the parsed expression.
     * @param parameterValues The parameter values.
     * @return The evaluation result in form of a {@link EvaluationValue}.
     * @throws EvaluationException In case there were problems during evaluation.
     */
    @Override
    public EvaluationValue evaluate(Expression expression, Token functionToken, EvaluationValue... parameterValues) throws EvaluationException {
        int min = parameterValues[0].getNumberValue().intValueExact();
        int max = parameterValues[1].getNumberValue().intValueExact();
        if (min > max) {
            String functionCall = String.format(
                    "%s(%d, %d)",
                    functionToken.getValue(),
                    min,
                    max
            );

            throw new IllegalArgumentException("计算函数错误: " + functionCall + " ,min 不能大于 max");
        }
        int result = ThreadLocalRandom.current().nextInt(min, max + 1);
        return expression.convertValue(result);
    }
}
