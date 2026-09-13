package org.qiuhua.server.module.itemlib.node.parser;

import java.util.ArrayList;
import java.util.List;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 加权单选节点解析器。
 */
public final class WeightNodeParser implements NodeParser {

    /**
     * 解析加权单选节点。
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
        List<String> values = argument == null ? toStrings(definition.getList("values")) : List.of(argument.split("\\|", -1));
        List<Entry> entries = new ArrayList<>();
        double totalWeight = 0;
        for (String value : values) {
            int separator = value.indexOf("::");
            if (separator <= 0) {
                throw new IllegalArgumentException("weight 节点值格式无效");
            }
            double weight = Double.parseDouble(value.substring(0, separator).trim());
            if (!Double.isFinite(weight) || weight < 0) {
                throw new IllegalArgumentException("weight 节点权重不能为负");
            }
            totalWeight += weight;
            entries.add(new Entry(weight, value.substring(separator + 2)));
        }
        if (totalWeight <= 0) {
            throw new IllegalArgumentException("weight 节点总权重必须大于 0");
        }
        double target = context.getRandom().nextDouble(totalWeight);
        double accumulated = 0;
        for (Entry entry : entries) {
            accumulated += entry.weight();
            if (target < accumulated) {
                return new NodeValue(engine.resolveText(entry.value(), itemDefinition, context), true);
            }
        }
        return new NodeValue(engine.resolveText(entries.getLast().value(), itemDefinition, context), true);
    }

    private List<String> toStrings(List<?> values) {
        return values.stream().map(String::valueOf).toList();
    }

    private record Entry(double weight, String value) {
    }
}
