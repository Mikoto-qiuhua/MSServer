package org.qiuhua.server.module.itemlib.node.parser;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;
import org.qiuhua.server.module.placeholder.PlaceholderManager;

/**
 * 公式计算节点解析器。
 */
public final class CalculationNodeParser implements NodeParser {

    /**
     * 解析公式计算节点。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 即时节点参数
     * @param context 节点解析上下文
     * @param engine 节点引擎
     * @return 节点解析结果
     */
    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        String formula = engine.resolveText(argument == null ? definition.getString("value", "") : argument,
                itemDefinition, context);
        if (formula.isEmpty()) {
            throw new IllegalArgumentException("calculation 节点公式不能为空");
        }
        Map<String, Object> variables = new HashMap<>(context.getVariables());
        double result = PlaceholderManager.doubleValue(formula, Double.NaN)
                .get(context.getPlayer(), null, variables);
        if (!Double.isFinite(result)) {
            throw new IllegalArgumentException("calculation 节点计算结果无效");
        }
        return new NodeValue(BigDecimal.valueOf(result).stripTrailingZeros().toPlainString(), true);
    }
}
