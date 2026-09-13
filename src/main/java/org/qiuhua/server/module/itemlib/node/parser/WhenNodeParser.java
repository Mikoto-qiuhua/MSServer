package org.qiuhua.server.module.itemlib.node.parser;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 条件分支节点解析器。
 */
public final class WhenNodeParser implements NodeParser {

    /**
     * 安全比较表达式。
     */
    private static final Pattern CONDITION_PATTERN = Pattern.compile("^\\s*value\\s*(==|!=|>=|<=|>|<)\\s*(.*?)\\s*$");

    /**
     * 解析按顺序匹配的条件分支。
     * conditions 中的映射项必须包含 condition 与 result，字符串项为无匹配结果。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 即时节点参数
     * @param context 节点解析上下文
     * @param engine 节点解析引擎
     * @return 首个匹配条件的结果，或无匹配结果
     */
    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        String value = engine.resolveText(argument == null ? definition.getString("value", "") : argument,
                itemDefinition, context);
        String defaultResult = "";
        List<?> conditions = definition.getList("conditions");
        for (Object entry : conditions) {
            if (entry instanceof Map<?, ?> conditionEntry) {
                String condition = getString(conditionEntry, "condition");
                String result = getString(conditionEntry, "result");
                if (condition.isEmpty()) {
                    throw new IllegalArgumentException("when 节点条件项缺少 condition");
                }
                String resolvedCondition = engine.resolveText(condition, itemDefinition, context);
                if (matches(value, resolvedCondition)) {
                    return new NodeValue(engine.resolveText(result, itemDefinition, context), true);
                }
                continue;
            }
            if (entry instanceof String result) {
                defaultResult = result;
                continue;
            }
            throw new IllegalArgumentException("when 节点 conditions 只能包含条件项或默认结果");
        }
        return new NodeValue(engine.resolveText(defaultResult, itemDefinition, context), true);
    }

    private String getString(Map<?, ?> values, String key) {
        Object value = values.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private boolean matches(String value, String condition) {
        Matcher matcher = CONDITION_PATTERN.matcher(condition);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("when 节点条件格式无效");
        }
        String operator = matcher.group(1);
        String expected = unquote(matcher.group(2));
        int comparison = compare(value, expected);
        return switch (operator) {
            case "==" -> comparison == 0;
            case "!=" -> comparison != 0;
            case ">" -> comparison > 0;
            case ">=" -> comparison >= 0;
            case "<" -> comparison < 0;
            case "<=" -> comparison <= 0;
            default -> false;
        };
    }

    private int compare(String value, String expected) {
        try {
            return new BigDecimal(value).compareTo(new BigDecimal(expected));
        } catch (NumberFormatException exception) {
            return value.compareTo(expected);
        }
    }

    private String unquote(String value) {
        if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
