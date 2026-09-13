package org.qiuhua.server.module.skill.config;

import org.qiuhua.server.base.skill.condition.ICondition;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 条件表达式解析器
 * <p>
 * 将条件表达式字符串解析为 ConditionExpression 树。
 * 支持运算符：!（取反）、&&（与）、||（或）、()（括号分组）。
 * 运算符优先级：! > && > ||，括号可改变优先级。
 * </p>
 *
 * <p>使用方式：</p>
 * <pre>
 * ConditionExpression expr = ConditionExpressionParser.parse("!health{h=<50} || (hasAura{n=fire} && distance{d=<10})");
 * boolean result = expr.evaluate(metadata);
 * </pre>
 *
 * <p>解析算法：双栈法（操作数栈 + 运算符栈），类似表达式求值。</p>
 */
public final class ConditionExpressionParser {

    /**
     * 私有构造函数，工具类禁止实例化
     */
    private ConditionExpressionParser() {
    }

    /**
     * 解析条件表达式字符串
     *
     * @param input 条件表达式字符串，如 "!health{h=<50} || (hasAura{n=fire} && distance{d=<10})"
     * @return 条件表达式树，输入为空时返回 null
     * @throws IllegalArgumentException 解析失败时抛出
     */
    public static ConditionExpression parse(String input) {
        if (input == null || input.isEmpty()) {
            return null;
        }

        Deque<ConditionExpression> operands = new ArrayDeque<>();
        Deque<String> operators = new ArrayDeque<>();

        int i = 0;
        while (i < input.length()) {
            char c = input.charAt(i);

            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }

            if (c == '(') {
                operators.push("(");
                i++;
            } else if (c == ')') {
                while (!operators.isEmpty() && !operators.peek().equals("(")) {
                    applyOperator(operands, operators.pop());
                }
                if (operators.isEmpty()) {
                    throw new IllegalArgumentException("括号不匹配，缺少 '('");
                }
                operators.pop();
                i++;
            } else if (c == '!') {
                operators.push("!");
                i++;
            } else if (c == '&' && i + 1 < input.length() && input.charAt(i + 1) == '&') {
                while (!operators.isEmpty() && hasPrecedence(operators.peek(), "&&")) {
                    applyOperator(operands, operators.pop());
                }
                operators.push("&&");
                i += 2;
            } else if (c == '|' && i + 1 < input.length() && input.charAt(i + 1) == '|') {
                while (!operators.isEmpty() && hasPrecedence(operators.peek(), "||")) {
                    applyOperator(operands, operators.pop());
                }
                operators.push("||");
                i += 2;
            } else if (Character.isLetter(c) || c == '_') {
                // 解析原子条件：条件ID{参数}
                StringBuilder conditionName = new StringBuilder();
                while (i < input.length() &&
                        (Character.isLetterOrDigit(input.charAt(i)) || input.charAt(i) == '_')) {
                    conditionName.append(input.charAt(i));
                    i++;
                }

                Map<String, Object> params = new HashMap<>();

                // 跳过空白
                while (i < input.length() && Character.isWhitespace(input.charAt(i))) {
                    i++;
                }

                // 解析参数块 {key=value;key=value}
                if (i < input.length() && input.charAt(i) == '{') {
                    int braceDepth = 1;
                    StringBuilder paramsStr = new StringBuilder();
                    i++;
                    while (i < input.length() && braceDepth > 0) {
                        char bc = input.charAt(i);
                        if (bc == '{') {
                            braceDepth++;
                        }
                        if (bc == '}') {
                            braceDepth--;
                        }
                        if (braceDepth > 0) {
                            paramsStr.append(bc);
                        }
                        i++;
                    }
                    if (braceDepth != 0) {
                        throw new IllegalArgumentException("条件参数括号未闭合");
                    }
                    params = parseParams(paramsStr.toString());
                }

                String conditionId = conditionName.toString();
                ICondition condition = ConditionFactory.buildCondition(conditionId, params);
                if (condition != null) {
                    operands.push(new ConditionExpression(condition));
                } else {
                    MSLogger.warn("条件表达式解析：跳过未注册的条件 {}", conditionId);
                }
            } else {
                throw new IllegalArgumentException("条件表达式中存在非法字符: '" + c + "' 位置: " + i);
            }
        }

        while (!operators.isEmpty()) {
            String op = operators.pop();
            if (op.equals("(") || op.equals(")")) {
                throw new IllegalArgumentException("括号不匹配，多余的 '" + op + "'");
            }
            applyOperator(operands, op);
        }

        if (operands.size() != 1) {
            throw new IllegalArgumentException("条件表达式缺少运算符或操作数");
        }
        return operands.pop();
    }

    /**
     * 解析参数键值对字符串
     * <p>
     * 格式：key=value;key=value
     * 支持在参数值中使用括号（如条件表达式嵌套时的参数值）
     * </p>
     *
     * @param paramsStr 参数字符串
     * @return 参数 Map
     */
    private static Map<String, Object> parseParams(String paramsStr) {
        Map<String, Object> params = new HashMap<>();
        if (paramsStr == null || paramsStr.isEmpty()) {
            return params;
        }

        String[] pairs = paramsStr.split(";");
        for (String pair : pairs) {
            int eqIndex = pair.indexOf('=');
            if (eqIndex > 0) {
                String key = pair.substring(0, eqIndex).trim();
                String value = pair.substring(eqIndex + 1).trim();
                params.put(key, value);
            }
        }
        return params;
    }

    /**
     * 判断运算符 op1 的优先级是否高于或等于 op2
     *
     * @param op1 运算符1
     * @param op2 运算符2
     * @return true 表示 op1 优先级 >= op2 优先级
     */
    private static boolean hasPrecedence(String op1, String op2) {
        if (op1.equals("(")) {
            return false;
        }
        int p1 = getPriority(op1);
        int p2 = getPriority(op2);
        return p1 >= p2;
    }

    /**
     * 获取运算符优先级（数值越大优先级越高）
     *
     * @param op 运算符
     * @return 优先级数值
     */
    private static int getPriority(String op) {
        return switch (op) {
            case "!" -> 3;
            case "&&" -> 2;
            case "||" -> 1;
            default -> 0;
        };
    }

    /**
     * 应用运算符，从操作数栈弹出操作数并构建表达式节点
     *
     * @param operands 操作数栈
     * @param op       运算符
     * @throws IllegalArgumentException 如果操作数不足
     */
    private static void applyOperator(Deque<ConditionExpression> operands, String op) {
        switch (op) {
            case "!" -> {
                if (operands.isEmpty()) {
                    throw new IllegalArgumentException("取反运算符 '!' 缺少操作数");
                }
                ConditionExpression operand = operands.pop();
                operands.push(new ConditionExpression(ConditionExpression.NodeType.NOT, List.of(operand)));
            }
            case "&&" -> {
                if (operands.size() < 2) {
                    throw new IllegalArgumentException("与运算符 '&&' 缺少操作数");
                }
                ConditionExpression right = operands.pop();
                ConditionExpression left = operands.pop();
                operands.push(new ConditionExpression(ConditionExpression.NodeType.AND, List.of(left, right)));
            }
            case "||" -> {
                if (operands.size() < 2) {
                    throw new IllegalArgumentException("或运算符 '||' 缺少操作数");
                }
                ConditionExpression right = operands.pop();
                ConditionExpression left = operands.pop();
                operands.push(new ConditionExpression(ConditionExpression.NodeType.OR, List.of(left, right)));
            }
            default -> throw new IllegalArgumentException("未知运算符: " + op);
        }
    }
}