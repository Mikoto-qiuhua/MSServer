package org.qiuhua.server.module.itemlib.node.parser;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeParser;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.node.NodeValue;

/**
 * 高斯随机数节点解析器。
 */
public final class GaussianNodeParser implements NodeParser {

    /**
     * 解析高斯随机数节点。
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
        double base = value(definition, "base", 0, itemDefinition, context, engine);
        double spread = value(definition, "spread", 1, itemDefinition, context, engine);
        double maxSpread = value(definition, "max_spread", "maxSpread", Double.POSITIVE_INFINITY,
                itemDefinition, context, engine);
        double min = value(definition, "min", Double.NEGATIVE_INFINITY, itemDefinition, context, engine);
        double max = value(definition, "max", Double.POSITIVE_INFINITY, itemDefinition, context, engine);
        int fixed = definition.getInt("fixed", 0);
        if (!Double.isFinite(base) || !Double.isFinite(spread) || spread < 0 || maxSpread < 0 || min > max
                || fixed < 0 || fixed > 12) {
            throw new IllegalArgumentException("gaussian 节点参数无效");
        }
        double gaussian = Math.sqrt(-2 * Math.log(Math.max(context.getRandom().nextDouble(), Double.MIN_VALUE)))
                * Math.cos(2 * Math.PI * context.getRandom().nextDouble());
        double result = base + gaussian * spread;
        if (Double.isFinite(maxSpread)) {
            result = Math.max(base - maxSpread, Math.min(base + maxSpread, result));
        }
        result = Math.max(min, Math.min(max, result));
        return new NodeValue(BigDecimal.valueOf(result).setScale(fixed, RoundingMode.HALF_UP).toPlainString(), true);
    }

    private double value(NodeDefinition definition, String key, double defaultValue, ItemDefinition itemDefinition,
                         NodeResolutionContext context, NodeEngine engine) {
        return value(definition, key, null, defaultValue, itemDefinition, context, engine);
    }

    private double value(NodeDefinition definition, String key, String alternativeKey, double defaultValue,
                         ItemDefinition itemDefinition, NodeResolutionContext context, NodeEngine engine) {
        String value = definition.getString(key, String.valueOf(defaultValue));
        if (alternativeKey != null && !definition.getValues().containsKey(key)) {
            value = definition.getString(alternativeKey, value);
        }
        return Double.parseDouble(engine.resolveText(value, itemDefinition, context));
    }
}
