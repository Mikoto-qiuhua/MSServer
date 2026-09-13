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
 * 等概率字符串节点解析器。
 */
public final class StringsNodeParser implements NodeParser {

    /**
     * 解析等概率字符串节点。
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
        List<String> values = argument == null ? toStrings(definition.getList("values")) : split(argument);
        if (values.isEmpty()) {
            throw new IllegalArgumentException("strings 节点至少需要一个值");
        }
        String value = values.get(context.getRandom().nextInt(values.size()));
        return new NodeValue(engine.resolveText(value, itemDefinition, context), true);
    }

    private List<String> toStrings(List<?> values) {
        List<String> result = new ArrayList<>();
        for (Object value : values) {
            if (value != null) {
                result.add(String.valueOf(value));
            }
        }
        return result;
    }

    private List<String> split(String value) {
        List<String> result = new ArrayList<>();
        for (String part : value.split("(?<!\\\\)_", -1)) {
            result.add(part.replace("\\_", "_"));
        }
        return result;
    }
}
