package org.qiuhua.server.module.itemlib.render;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.attribute.AttributeDataConfig;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.attribute.AttributeNBTData;
import org.qiuhua.server.module.attribute.ReadPattern;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.utils.script.evalex.EvalExContext;

/**
 * 渲染物品属性及属性展示节点。
 */
public class ItemAttributeRenderer {

    /**
     * 渲染物品属性。
     *
     * @param itemStack 原始物品
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @return 写入属性后的物品
     */
    public ItemStack render(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context,
                            NodeEngine nodeEngine) {
        if (context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY) {
            List<AttributeNBTData> existing = AttributeManager.getItemAttributeNBTData(itemStack);
            context.getRuntimeValues().put("attributes", String.join("\n",
                    formatItemAttributes(existing, definition.getAttributeFormat())));
            return itemStack;
        }
        AttributeResolveResult result = resolveAttributeMap(itemStack, definition, context, nodeEngine);
        context.getRefreshResult().setAttributeDefaultValues(toDefaultValues(result));
        return AttributeManager.writeAttributeData(itemStack, result.toList());
    }

    /**
     * 将物品属性写入物品构建器。
     *
     * @param builder 物品构建器
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     */
    public void render(ItemStack.Builder builder, ItemDefinition definition, NodeResolutionContext context,
                       NodeEngine nodeEngine) {
        AttributeResolveResult result = resolveAttributeMap(null, definition, context, nodeEngine);
        context.getRefreshResult().setAttributeDefaultValues(toDefaultValues(result));
        AttributeManager.writeAttributeData(builder, result.toList());
    }

    private AttributeResolveResult resolveAttributeMap(ItemStack itemStack, ItemDefinition definition,
                                                       NodeResolutionContext context, NodeEngine nodeEngine) {
        AttributeResolveResult result = new AttributeResolveResult();
        if (context.getParseMode() == NodeResolutionContext.ParseMode.PACK) {
            context.getRuntimeValues().put("attributes", "");
            return result;
        }
        List<AttributeNBTData> newAttrs = resolveNewAttributes(definition, context, nodeEngine);
        if (context.getParseMode() == NodeResolutionContext.ParseMode.CREATE
                || context.getParseMode() == NodeResolutionContext.ParseMode.REROLL
                || context.getRefreshMode() == ItemUpdatePolicy.REBUILD) {
            for (AttributeNBTData attr : newAttrs) {
                result.attributes.put(attr.getUuid(), attr);
                result.defaultAttributes.put(attr.getUuid(), attr);
            }
            updateAttributeDisplay(result.attributes, definition, context);
            return result;
        }
        ItemData itemData = context.getItemData();
        Map<String, Object> oldDefaults = itemData == null ? Map.of() : itemData.getAttributeDefaultValues();
        Map<String, AttributeNBTData> actual = readActualAttributes(itemStack);
        boolean reset = context.getRefreshMode() == ItemUpdatePolicy.RESET_EXTERNAL;
        List<String> defaultUuids = new ArrayList<>(oldDefaults.keySet());
        Set<String> matchedUuids = new LinkedHashSet<>();
        for (AttributeNBTData newAttr : newAttrs) {
            String matchedUuid = findMatchedUuid(defaultUuids, matchedUuids, oldDefaults, newAttr);
            if (matchedUuid == null) {
                result.attributes.put(newAttr.getUuid(), newAttr);
                result.defaultAttributes.put(newAttr.getUuid(), newAttr);
                continue;
            }
            matchedUuids.add(matchedUuid);
            Map<String, Object> defaultMap = asDefaultMap(oldDefaults.get(matchedUuid));
            AttributeNBTData actualAttr = actual.get(matchedUuid);
            // 配置默认值与实际属性沿用同一 UUID，外部修改不能成为新的配置默认值。
            AttributeNBTData newDefault = new AttributeNBTData(newAttr.getAttributeKey(),
                    newAttr.getAttributeName(), newAttr.getReadPattern(), newAttr.getAmount(),
                    newAttr.getEnchantmentCount(), matchedUuid);
            if (actualAttr == null || reset || sameAsDefault(actualAttr, defaultMap)) {
                result.attributes.put(matchedUuid, newDefault);
            }else {
                result.attributes.put(matchedUuid, actualAttr);
            }
            result.defaultAttributes.put(matchedUuid, newDefault);
        }
        if (!reset) {
            for (String uuid : actual.keySet()) {
                if (!oldDefaults.containsKey(uuid)) {
                    result.attributes.put(uuid, actual.get(uuid));
                }
            }
        }
        updateAttributeDisplay(result.attributes, definition, context);
        return result;
    }

    private List<AttributeNBTData> resolveNewAttributes(ItemDefinition definition, NodeResolutionContext context,
                                                        NodeEngine nodeEngine) {
        if (definition.getAttributes().isEmpty()) {
            context.getRuntimeValues().put("attributes", "");
            return List.of();
        }
        List<String> attributes = definition.getAttributes().stream()
                .map(attribute -> nodeEngine.resolveText(attribute, definition, context))
                .filter(attribute -> !attribute.isBlank() && !attribute.stripLeading().startsWith(":")
                        && !attribute.stripTrailing().endsWith(":"))
                .toList();
        EvalExContext evalExContext = new EvalExContext();
        if(context.getPlayer() != null) {
            evalExContext.addEntity(context.getPlayer()).addAttributes(context.getPlayer());
        }
        evalExContext.getVariables().putAll(createVariables(context));
        return AttributeManager.getListAttributeNBTData(attributes, evalExContext);
    }

    private Map<String, AttributeNBTData> readActualAttributes(ItemStack itemStack) {
        Map<String, AttributeNBTData> result = new LinkedHashMap<>();
        if (itemStack == null) {
            return result;
        }
        List<AttributeNBTData> actualList = AttributeManager.getItemAttributeNBTData(itemStack);
        for (AttributeNBTData data : actualList) {
            if (data.getUuid() != null) {
                result.put(data.getUuid(), data);
            }
        }
        return result;
    }

    private boolean sameAsDefault(AttributeNBTData actual, Map<String, Object> defaultMap) {
        if (!String.valueOf(defaultMap.get("attribute_key")).equals(actual.getAttributeKey())
                || !String.valueOf(defaultMap.get("read_pattern")).equals(actual.getReadPattern().toString())
                || !String.valueOf(defaultMap.get("attribute_name")).equals(actual.getAttributeName())) {
            return false;
        }
        double defaultAmount = defaultMap.get("amount") instanceof Number number ? number.doubleValue() : 0.0;
        if (Double.compare(defaultAmount, actual.getAmount()) != 0) {
            return false;
        }
        int defaultEnchantment = defaultMap.get("enchantment_count") instanceof Number number
                ? number.intValue() : 0;
        return defaultEnchantment == actual.getEnchantmentCount();
    }

    /**
     * 按旧默认值顺序为一条新配置属性寻找未占用的匹配 UUID。
     *
     * <p>匹配依据为 attribute_key + read_pattern，同一旧 UUID 只能被一条新属性占用，
     * 未找到时返回 null（视为配置新增属性）。</p>
     *
     * @param defaultUuids 旧默认值的 UUID 列表
     * @param matchedUuids 已被占用的 UUID 集合
     * @param oldDefaults 旧默认值映射
     * @param newAttr 新配置属性
     * @return 匹配的旧 UUID，未匹配返回 null
     */
    private String findMatchedUuid(List<String> defaultUuids, Set<String> matchedUuids,
                                   Map<String, Object> oldDefaults, AttributeNBTData newAttr) {
        for (String uuid : defaultUuids) {
            if (matchedUuids.contains(uuid)) {
                continue;
            }
            Map<String, Object> defaultMap = asDefaultMap(oldDefaults.get(uuid));
            String key = String.valueOf(defaultMap.get("attribute_key"));
            String pattern = String.valueOf(defaultMap.get("read_pattern"));
            if (newAttr.getAttributeKey().equals(key) && newAttr.getReadPattern().toString().equals(pattern)) {
                return uuid;
            }
        }
        return null;
    }

    private Map<String, Object> asDefaultMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> result.put(String.valueOf(key), nestedValue));
            return result;
        }
        return Map.of();
    }

    private Map<String, Object> toDefaultValues(AttributeResolveResult result) {
        Map<String, Object> defaults = new LinkedHashMap<>();
        for (Map.Entry<String, AttributeNBTData> entry : result.defaultAttributes.entrySet()) {
            String uuid = entry.getKey();
            AttributeNBTData data = entry.getValue();
            if (data != null) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("attribute_key", data.getAttributeKey());
                map.put("attribute_name", data.getAttributeName());
                map.put("read_pattern", data.getReadPattern().toString());
                map.put("amount", data.getAmount());
                map.put("enchantment_count", data.getEnchantmentCount());
                defaults.put(uuid, map);
            }
        }
        return defaults;
    }

    /**
     * 将属性数据格式化为展示文本。
     *
     * <p>每个属性按格式化模式各生成一行，支持占位符：
     * {@code {icon}} 属性图标、{@code {name}} 属性显示名、{@code {key}} 属性键、{@code {value}} 属性数值，
     * 数值按 {@link ReadPattern#DEFAULT} 输出原值、{@link ReadPattern#PERCENT} 输出百分比。</p>
     *
     * @param attributeNBTDataList 属性数据
     * @param format 格式化模式，为空时使用默认 {@code "{name}: {value}"}
     * @return 格式化后的文本列表
     */
    private static List<String> formatItemAttributes(List<AttributeNBTData> attributeNBTDataList, String format) {
        List<String> result = new ArrayList<>();
        if (attributeNBTDataList == null || attributeNBTDataList.isEmpty()) {
            return result;
        }
        String actualFormat = format == null || format.isEmpty() ? "{name}: {value}" : format;
        for (AttributeNBTData attributeData : attributeNBTDataList) {
            double amount = attributeData.getReadPattern() == ReadPattern.DEFAULT
                    ? attributeData.getAmount() : attributeData.getAmount() * 100;
            String value = BigDecimal.valueOf(amount)
                    .setScale(12, RoundingMode.HALF_UP)
                    .stripTrailingZeros()
                    .toPlainString();
            if (attributeData.getReadPattern() == ReadPattern.PERCENT) {
                value += "%";
            }
            AttributeDataConfig attributeConfig = AttributeManager.getAttributeDataConfig(attributeData.getAttributeKey());
            String icon = attributeConfig == null ? "" : attributeConfig.getIcon();
            result.add(actualFormat.replace("{icon}", icon).replace("{name}", attributeData.getAttributeName()).replace("{key}", attributeData.getAttributeKey()).replace("{value}", value));
        }
        return result;
    }

    private void updateAttributeDisplay(Map<String, AttributeNBTData> attributes, ItemDefinition definition,
                                        NodeResolutionContext context) {
        List<AttributeNBTData> list = new ArrayList<>(attributes.values());
        context.getRuntimeValues().put("attributes", String.join("\n",
                formatItemAttributes(list, definition.getAttributeFormat())));
    }

    private Map<String, Number> createVariables(NodeResolutionContext context) {
        Map<String, Number> variables = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : context.getVariables().entrySet()) {
            try {
                variables.put(entry.getKey(), Double.parseDouble(entry.getValue()));
            } catch (NumberFormatException ignored) {
            }
        }
        return variables;
    }

    private static class AttributeResolveResult {

        private final Map<String, AttributeNBTData> attributes = new LinkedHashMap<>();
        private final Map<String, AttributeNBTData> defaultAttributes = new LinkedHashMap<>();

        /**
         * 按插入顺序输出属性数据列表。
         *
         * @return 属性数据列表
         */
        private List<AttributeNBTData> toList() {
            return new ArrayList<>(attributes.values());
        }
    }
}
