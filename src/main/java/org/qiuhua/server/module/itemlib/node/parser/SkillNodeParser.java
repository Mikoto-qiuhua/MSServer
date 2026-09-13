package org.qiuhua.server.module.itemlib.node.parser;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 读取本次渲染技能元数据的保留节点。
 */
public class SkillNodeParser implements NodeParser {

    /**
     * 解析技能元数据。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 技能元数据键
     * @param context 节点解析上下文
     * @param engine 节点解析引擎
     * @return 技能元数据文本值
     */
    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        if (argument == null || argument.isEmpty()) {
            return new NodeValue("", false);
        }
        return new NodeValue(context.getRuntimeValues().getOrDefault("skill." + argument, ""), false);
    }
}
