package org.qiuhua.server.module.itemlib.node;

import org.qiuhua.server.module.itemlib.ItemDefinition;

/**
 * 节点类型解析器。
 */
public interface NodeParser {

    /**
     * 解析节点定义。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 即时节点参数，具名节点时为 null
     * @param context 节点解析上下文
     * @param engine 节点引擎
     * @return 节点解析结果
     */
    NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                    NodeResolutionContext context, NodeEngine engine);
}
