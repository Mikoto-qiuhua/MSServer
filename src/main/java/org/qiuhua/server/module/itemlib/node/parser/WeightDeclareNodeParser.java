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
 * 声明派生节点值的加权多选节点解析器。
 */
public final class WeightDeclareNodeParser implements NodeParser {

    /**
     * 解析声明派生节点值的加权多选节点。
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
        List<WeightedSelectionUtils.Entry> selectedEntries = WeightedSelectionUtils.select(entries,
                WeightedSelectionUtils.resolveAmount(definition, itemDefinition, context, engine),
                definition.getBoolean("allow_repeat", false), context);
        List<WeightedSelectionUtils.Entry> elseEntries = new ArrayList<>(entries);
        elseEntries.removeAll(selectedEntries);
        List<String> selected = new ArrayList<>(resolve(selectedEntries, itemDefinition, context, engine));
        List<String> elseValues = resolve(elseEntries, itemDefinition, context, engine);
        if (definition.getBoolean("shuffled", false)) {
            Collections.shuffle(selected, new java.util.Random(context.getRandom().nextLong()));
        }
        storeDerivedValues(definition.getId(), selected, elseValues, context);
        return new NodeValue(format(selected, definition), true);
    }

    private List<String> resolve(List<WeightedSelectionUtils.Entry> entries, ItemDefinition itemDefinition,
                                 NodeResolutionContext context, NodeEngine engine) {
        return entries.stream().map(entry -> engine.resolveText(entry.value(), itemDefinition, context)).toList();
    }

    private void storeDerivedValues(String id, List<String> selected, List<String> elseValues,
                                    NodeResolutionContext context) {
        for (int index = 0; index < selected.size(); index++) {
            context.getDefaultValues().put(id + "." + index, selected.get(index));
        }
        context.getDefaultValues().put(id + ".length", String.valueOf(selected.size()));
        for (int index = 0; index < elseValues.size(); index++) {
            context.getDefaultValues().put(id + ".else." + index, elseValues.get(index));
        }
        context.getDefaultValues().put(id + ".else.length", String.valueOf(elseValues.size()));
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
