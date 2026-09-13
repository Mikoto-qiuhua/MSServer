package org.qiuhua.server.module.itemlib.node.parser;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 区间随机数节点解析器。
 */
public final class NumberNodeParser implements NodeParser {

    /**
     * 解析区间随机数节点。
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
        List<String> arguments = argument == null ? List.of(definition.getString("min", "0"),
                definition.getString("max", "0"), definition.getString("fixed", "0")) : split(argument);
        if (arguments.size() < 2) {
            throw new IllegalArgumentException("number 节点需要 min 和 max");
        }
        double min = Double.parseDouble(engine.resolveText(arguments.get(0), itemDefinition, context));
        double max = Double.parseDouble(engine.resolveText(arguments.get(1), itemDefinition, context));
        int fixed = arguments.size() > 2 ? Integer.parseInt(arguments.get(2)) : definition.getInt("fixed", 0);
        if (!Double.isFinite(min) || !Double.isFinite(max) || min > max || fixed < 0 || fixed > 12) {
            throw new IllegalArgumentException("number 节点范围或精度无效");
        }
        double value = min == max ? min : min + context.getRandom().nextDouble() * (max - min);
        return new NodeValue(BigDecimal.valueOf(value).setScale(fixed, RoundingMode.HALF_UP).toPlainString(), true);
    }

    private List<String> split(String value) {
        return List.of(value.split("(?<!\\\\)_", -1)).stream().map(part -> part.replace("\\_", "_")).toList();
    }
}
