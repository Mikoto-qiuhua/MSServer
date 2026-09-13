package org.qiuhua.server.module.itemlib.node.parser;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 重复文本节点解析器。
 */
public final class RepeatNodeParser implements NodeParser {

    /**
     * 允许的最大重复次数。
     */
    private static final int MAX_REPEAT = 256;

    /**
     * 解析重复文本节点。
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
        String content = argument == null ? definition.getString("content", "") : argument;
        int repeat = definition.getInt("repeat", definition.getInt("amount", 1));
        if (repeat < 0 || repeat > MAX_REPEAT) {
            throw new IllegalArgumentException("repeat 节点次数必须在 0 到 " + MAX_REPEAT + " 之间");
        }
        String separator = definition.getString("separator", "\n").replace("\\n", "\n");
        String resolved = engine.resolveText(content, itemDefinition, context);
        return new NodeValue(String.join(separator, java.util.Collections.nCopies(repeat, resolved)), true);
    }
}
