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
 * 列表拼接节点解析器。
 */
public final class JoinNodeParser implements NodeParser {

    /**
     * 解析列表拼接节点。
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
        List<String> values = new ArrayList<>();
        for (Object value : definition.getList("list")) {
            values.add(engine.resolveText(String.valueOf(value), itemDefinition, context));
        }
        if (definition.getBoolean("shuffled", false)) {
            shuffle(values, context);
        }
        int limit = definition.getInt("limit", values.size());
        if (limit < 0) {
            throw new IllegalArgumentException("join 节点 limit 不能为负");
        }
        boolean truncated = values.size() > limit;
        List<String> selected = values.subList(0, Math.min(values.size(), limit));
        String separator = decode(definition.getString("separator", ""));
        String result = String.join(separator, selected);
        if (truncated) {
            result += decode(definition.getString("truncated", ""));
        }
        return new NodeValue(decode(definition.getString("prefix", "")) + result
                + decode(definition.getString("postfix", "")), true);
    }

    private void shuffle(List<String> values, NodeResolutionContext context) {
        for (int index = values.size() - 1; index > 0; index--) {
            int target = context.getRandom().nextInt(index + 1);
            Collections.swap(values, index, target);
        }
    }

    private String decode(String value) {
        return value.replace("\\n", "\n");
    }
}
