package org.qiuhua.server.module.itemlib.node.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 加权多选拼接节点解析器，默认不重复抽取。
 */
public final class WeightJoinNodeParser implements NodeParser {

    /**
     * 解析加权多选拼接节点。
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
        List<WeightedSelectionUtils.Entry> entries = WeightedSelectionUtils.parse(definition.getList("values"),
                itemDefinition, context, engine);
        List<String> values = new ArrayList<>(WeightedSelectionUtils.select(entries,
                WeightedSelectionUtils.resolveAmount(definition, itemDefinition, context, engine),
                definition.getBoolean("allow_repeat", false), context).stream()
                .map(entry -> engine.resolveText(entry.value(), itemDefinition, context)).toList());
        if (definition.getBoolean("shuffled", false)) {
            Collections.shuffle(values, new java.util.Random(context.getRandom().nextLong()));
        }
        return new NodeValue(format(values, definition), true);
    }

    private String format(List<String> values, NodeDefinition definition) {
        return decode(definition.getString("prefix", ""))
                + String.join(decode(definition.getString("separator", "")), values)
                + decode(definition.getString("postfix", ""));
    }

    private String decode(String value) {
        return value.replace("\\n", "\n");
    }
}
