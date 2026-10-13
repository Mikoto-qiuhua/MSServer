package org.qiuhua.server.module.itemlib.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.enchantment.EnchantmentComponent;
import org.qiuhua.server.module.enchantment.EnchantmentDefinition;
import org.qiuhua.server.module.enchantment.EnchantmentManager;
import org.qiuhua.server.module.enchantment.EnchantmentNBTData;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 将附魔组件写入物品。
 */
public class EnchantmentComponentRenderer {

    /**
     * 将附魔组件写入物品。
     *
     * @param itemStack 原始物品
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @return 写入后的物品
     */
    public ItemStack render(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context,
                            NodeEngine nodeEngine) {
        if (context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY) {
            return itemStack;
        }
        EnchantmentResolveResult result = resolveEnchantments(itemStack, definition, context, nodeEngine);
        context.getRefreshResult().setEnchantmentDefaultValues(toDefaultValues(result));
        return EnchantmentManager.writeEnchantment(itemStack, result.toList());
    }

    /**
     * 将附魔组件写入物品构建器。
     *
     * @param builder 物品构建器
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     */
    public void render(ItemStack.Builder builder, ItemDefinition definition, NodeResolutionContext context,
                       NodeEngine nodeEngine) {
        EnchantmentResolveResult result = resolveEnchantments(null, definition, context, nodeEngine);
        context.getRefreshResult().setEnchantmentDefaultValues(toDefaultValues(result));
        EnchantmentManager.writeEnchantment(builder, result.toList());
    }

    private EnchantmentResolveResult resolveEnchantments(ItemStack itemStack, ItemDefinition definition,
                                                          NodeResolutionContext context, NodeEngine nodeEngine) {
        EnchantmentResolveResult result = new EnchantmentResolveResult();
        List<EnchantmentNBTData> newEnchantments = resolveNewEnchantments(definition, context, nodeEngine);
        if (context.getParseMode() == NodeResolutionContext.ParseMode.PACK
                || context.getParseMode() == NodeResolutionContext.ParseMode.CREATE
                || context.getParseMode() == NodeResolutionContext.ParseMode.REROLL
                || context.getRefreshMode() == ItemUpdatePolicy.REBUILD) {
            for (EnchantmentNBTData enchantment : newEnchantments) {
                result.enchantments.put(enchantment.getUuid(), enchantment);
                result.internalUuids.add(enchantment.getUuid());
            }
            return result;
        }

        ItemData itemData = context.getItemData();
        Map<String, Object> oldDefaults = itemData == null ? Map.of() : itemData.getEnchantmentDefaultValues();
        Map<String, EnchantmentNBTData> actual = readActualEnchantments(itemStack);
        boolean reset = context.getRefreshMode() == ItemUpdatePolicy.RESET_EXTERNAL;
        List<String> defaultUuids = new ArrayList<>(oldDefaults.keySet());
        Set<String> matchedUuids = new LinkedHashSet<>();
        for (EnchantmentNBTData newEnchantment : newEnchantments) {
            String matchedUuid = findMatchedUuid(defaultUuids, matchedUuids, oldDefaults, newEnchantment);
            if (matchedUuid == null) {
                result.enchantments.put(newEnchantment.getUuid(), newEnchantment);
                result.internalUuids.add(newEnchantment.getUuid());
                continue;
            }
            matchedUuids.add(matchedUuid);
            Map<String, Object> defaultMap = asDefaultMap(oldDefaults.get(matchedUuid));
            EnchantmentNBTData actualEnchantment = actual.get(matchedUuid);
            if (actualEnchantment == null || reset || sameAsDefault(actualEnchantment, defaultMap)) {
                result.enchantments.put(matchedUuid,
                        new EnchantmentNBTData(newEnchantment.getEnchantmentId(), newEnchantment.getLevel(), matchedUuid));
            } else {
                result.enchantments.put(matchedUuid, actualEnchantment);
            }
            result.internalUuids.add(matchedUuid);
        }
        if (!reset) {
            for (Map.Entry<String, EnchantmentNBTData> entry : actual.entrySet()) {
                if (!oldDefaults.containsKey(entry.getKey())) {
                    result.enchantments.put(entry.getKey(), entry.getValue());
                }
            }
        }
        return result;
    }

    private List<EnchantmentNBTData> resolveNewEnchantments(ItemDefinition definition, NodeResolutionContext context,
                                                             NodeEngine nodeEngine) {
        EnchantmentComponent component = definition.getEnchantment();
        if (component == null || component.getEnchantments().isEmpty()) {
            return List.of();
        }
        List<EnchantmentNBTData> result = new ArrayList<>();
        List<EnchantmentComponent.Entry> entries = component.getEnchantments();
        for (int index = 0; index < entries.size(); index++) {
            EnchantmentComponent.Entry entry = entries.get(index);
            if (context.getParseMode() == NodeResolutionContext.ParseMode.PACK && entry.hasNodeReference()) {
                if (!entry.hasDynamicEnchantmentId()) {
                    if (isUnregisteredEnchantment(entry.getEnchantmentId())) {
                        debugInvalid(definition, index, "未注册附魔: " + entry.getEnchantmentId());
                    }
                }
                continue;
            }
            String enchantmentId;
            try {
                enchantmentId = nodeEngine.resolveText(entry.getEnchantmentId(), definition, context).trim();
            } catch (RuntimeException exception) {
                debugInvalid(definition, index, "附魔 ID 解析失败: " + exception.getMessage());
                continue;
            }
            if (enchantmentId.isEmpty()) {
                debugInvalid(definition, index, "附魔 ID 解析后为空");
                continue;
            }
            if (isUnregisteredEnchantment(enchantmentId)) {
                debugInvalid(definition, index, "未注册附魔: " + enchantmentId);
                continue;
            }
            String levelValue;
            try {
                levelValue = nodeEngine.resolveText(entry.getLevel(), definition, context).trim();
            } catch (RuntimeException exception) {
                debugInvalid(definition, index, "附魔等级解析失败: " + exception.getMessage());
                continue;
            }
            int level;
            try {
                level = Integer.parseInt(levelValue);
            } catch (NumberFormatException exception) {
                debugInvalid(definition, index, "附魔等级必须为整数: " + levelValue);
                continue;
            }
            if (level < 1) {
                debugInvalid(definition, index, "附魔等级必须大于 0: " + levelValue);
                continue;
            }
            result.add(new EnchantmentNBTData(enchantmentId, level, entry.getUuid()));
        }
        return result;
    }

    private boolean isUnregisteredEnchantment(String enchantmentId) {
        EnchantmentDefinition enchantmentDefinition = EnchantmentManager.enchantments.get(enchantmentId);
        return enchantmentDefinition == null;
    }

    private void debugInvalid(ItemDefinition definition, int index, String reason) {
        MSLogger.debug("物品库物品 {} 的 enchantment[{}] 已跳过: {}", definition.getId(), index + 1, reason);
    }

    private Map<String, EnchantmentNBTData> readActualEnchantments(ItemStack itemStack) {
        Map<String, EnchantmentNBTData> result = new LinkedHashMap<>();
        if (itemStack == null) {
            return result;
        }
        for (EnchantmentNBTData data : EnchantmentManager.getItemEnchantmentNBTData(itemStack)) {
            if (data.getUuid() != null) {
                result.put(data.getUuid(), data);
            }
        }
        return result;
    }

    private String findMatchedUuid(List<String> defaultUuids, Set<String> matchedUuids,
                                   Map<String, Object> oldDefaults, EnchantmentNBTData newEnchantment) {
        for (String uuid : defaultUuids) {
            if (matchedUuids.contains(uuid)) {
                continue;
            }
            Map<String, Object> defaultMap = asDefaultMap(oldDefaults.get(uuid));
            if (newEnchantment.getEnchantmentId().equals(String.valueOf(defaultMap.get("enchantment_id")))) {
                return uuid;
            }
        }
        return null;
    }

    private boolean sameAsDefault(EnchantmentNBTData actual, Map<String, Object> defaultMap) {
        if (!actual.getEnchantmentId().equals(String.valueOf(defaultMap.get("enchantment_id")))) {
            return false;
        }
        Object defaultLevel = defaultMap.get("level");
        return defaultLevel instanceof Number number && number.intValue() == actual.getLevel();
    }

    private Map<String, Object> asDefaultMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> result.put(String.valueOf(key), nestedValue));
            return result;
        }
        return Map.of();
    }

    private Map<String, Object> toDefaultValues(EnchantmentResolveResult result) {
        Map<String, Object> defaults = new LinkedHashMap<>();
        for (String uuid : result.internalUuids) {
            EnchantmentNBTData data = result.enchantments.get(uuid);
            if (data != null) {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("enchantment_id", data.getEnchantmentId());
                value.put("level", data.getLevel());
                defaults.put(uuid, value);
            }
        }
        return defaults;
    }

    private static class EnchantmentResolveResult {

        private final Map<String, EnchantmentNBTData> enchantments = new LinkedHashMap<>();
        private final Set<String> internalUuids = new LinkedHashSet<>();

        private List<EnchantmentNBTData> toList() {
            return new ArrayList<>(enchantments.values());
        }
    }
}
