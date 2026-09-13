package org.qiuhua.server.module.itemlib.node.parser;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 创建物品时读取临时变量的初始化节点解析器。
 */
public final class VariableNodeParser implements NodeParser {

    /**
     * 解析临时变量。
     *
     * @param definition 节点定义
     * @param itemDefinition 当前物品定义
     * @param argument 即时节点参数
     * @param context 节点解析上下文
     * @param engine 节点解析引擎
     * @return 临时变量值及默认值缓存标记
     */
    @Override
    public NodeValue parse(NodeDefinition definition, ItemDefinition itemDefinition, String argument,
                           NodeResolutionContext context, NodeEngine engine) {
        String key = argument == null ? definition.getString("value", "") : getKey(argument);
        key = key.trim();
        if (key.isEmpty()) {
            throw new IllegalArgumentException("variable 节点变量名不能为空");
        }
        String value = context.getVariables().get(key);
        if (value == null) {
            String defaultValue = getDefaultValue(definition, argument);
            if (defaultValue != null) {
                return new NodeValue(engine.resolveText(defaultValue, itemDefinition, context), true);
            }
            return new NodeValue("<variable::" + key + ">", false);
        }
        return new NodeValue(value, true);
    }

    private String getKey(String argument) {
        int separator = argument.indexOf("::");
        return separator < 0 ? argument : argument.substring(0, separator);
    }

    private String getDefaultValue(NodeDefinition definition, String argument) {
        if (argument == null) {
            return definition.getValues().containsKey("default") ? definition.getString("default", "") : null;
        }
        int separator = argument.indexOf("::");
        return separator < 0 ? null : argument.substring(separator + 2);
    }
}
