package org.qiuhua.server.module.itemlib.node.parser;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 读取本次渲染属性展示文本的保留节点。
 */
public class AttributesNodeParser implements NodeParser {

    /**
     * 解析属性展示文本。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 即时节点参数
     * @param context 节点解析上下文
     * @param engine 节点引擎
     * @return 属性展示文本
     */
    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        return new NodeValue(context.getRuntimeValues().getOrDefault("attributes", ""), false);
    }
}
