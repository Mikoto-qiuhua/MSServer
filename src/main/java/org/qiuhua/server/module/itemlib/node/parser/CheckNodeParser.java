package org.qiuhua.server.module.itemlib.node.parser;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 条件检查节点解析器。
 */
public final class CheckNodeParser implements NodeParser {

    /**
     * 安全比较表达式。
     */
    private static final Pattern CONDITION_PATTERN = Pattern.compile("^\\s*value\\s*(==|!=|>=|<=|>|<)\\s*(.*?)\\s*$");

    /**
     * 解析条件检查节点。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 即时节点参数
     * @param context 节点解析上下文
     * @param engine 节点解析引擎
     * @return 节点解析结果
     */
    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        String value = engine.resolveText(argument == null ? definition.getString("value", "") : argument,
                itemDefinition, context);
        String condition = engine.resolveText(definition.getString("condition", ""), itemDefinition, context);
        return new NodeValue(String.valueOf(matches(value, condition)), true);
    }

    private boolean matches(String value, String condition) {
        Matcher matcher = CONDITION_PATTERN.matcher(condition);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("check 节点条件格式无效");
        }
        int comparison = compare(value, unquote(matcher.group(2)));
        return switch (matcher.group(1)) {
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
