package org.qiuhua.server.module.itemlib.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.utils.TagMapToNbtConverter;

/**
 * 渲染原版物品组件。
 */
public class VanillaComponentRenderer {

    /**
     * 渲染原版组件与自定义 NBT。
     *
     * @param itemStack 原始物品
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @return 渲染后的物品
     */
    public ItemStack render(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context,
                            NodeEngine nodeEngine) {
        ItemStack result = itemStack.with(DataComponents.MAX_STACK_SIZE, definition.getMaxStackSize());
        if (definition.isHideTooltip()) {
            result = result.with(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()));
        }else {
            result = result.without(DataComponents.TOOLTIP_DISPLAY);
        }
        if (context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY) {
            return result.withTag(Tag.String("TOOLTIP_DISPLAY"), Boolean.toString(definition.isHideTooltip()));
        }
        Map<String, Object> newDefaults = resolveNbt(definition.getNbt(), definition, context, nodeEngine);
        if (context.getParseMode() == NodeResolutionContext.ParseMode.CREATE
                || context.getParseMode() == NodeResolutionContext.ParseMode.PACK) {
            context.getRefreshResult().setNbtDefaultValues(newDefaults);
            if (!newDefaults.isEmpty()) {
                result = TagMapToNbtConverter.convertTagMapToItem(result, newDefaults);
            }
        }else {
            ItemData itemData = context.getItemData();
            Map<String, Object> oldDefaults = itemData == null ? Map.of() : itemData.getNbtDefaultValues();
            Map<String, Object> external = itemData == null ? Map.of() : itemData.getNbtCurrentValues();
            Map<String, Object> actual = TagMapToNbtConverter.getItemTagMap(result);
            boolean reset = context.getRefreshMode() == ItemUpdatePolicy.RESET_EXTERNAL
                    || context.getRefreshMode() == ItemUpdatePolicy.REBUILD
                    || context.getParseMode() == NodeResolutionContext.ParseMode.REROLL;
            MergeUtils.MergeResult merge = MergeUtils.mergeStructured(oldDefaults, newDefaults, external, actual, reset);
            context.getRefreshResult().setNbtDefaultValues(newDefaults);
            context.getRefreshResult().setNbtCurrentValues(merge.getExternal());
            result = TagMapToNbtConverter.convertTagMapToItem(result, merge.getActual());
        }
        return result.withTag(Tag.String("TOOLTIP_DISPLAY"), Boolean.toString(definition.isHideTooltip()));
    }

    /**
     * 将原版组件与自定义 NBT 写入物品构建器。
     *
     * @param builder 物品构建器
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     */
    public void render(ItemStack.Builder builder, ItemDefinition definition, NodeResolutionContext context,
                       NodeEngine nodeEngine) {
        builder.maxStackSize(definition.getMaxStackSize());
        if (definition.isHideTooltip()) {
            builder.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()));
        }else {
            builder.remove(DataComponents.TOOLTIP_DISPLAY);
        }
        Map<String, Object> newDefaults = resolveNbt(definition.getNbt(), definition, context, nodeEngine);
        context.getRefreshResult().setNbtDefaultValues(newDefaults);
        if (!newDefaults.isEmpty()) {
            TagMapToNbtConverter.convertTagMapToItem(builder, newDefaults);
        }
        builder.setTag(Tag.String("TOOLTIP_DISPLAY"), Boolean.toString(definition.isHideTooltip()));
    }

    private Map<String, Object> resolveNbt(Map<String, Object> nbt, ItemDefinition definition,
                                           NodeResolutionContext context, NodeEngine nodeEngine) {
        Map<String, Object> result = new LinkedHashMap<>();
        nbt.forEach((key, value) -> result.put(key, resolveValue(value, definition, context, nodeEngine)));
        return Map.copyOf(result);
    }

    private Object resolveValue(Object value, ItemDefinition definition, NodeResolutionContext context,
                                NodeEngine nodeEngine) {
        if (value instanceof String string) {
            String trimmed = string.trim();
            if (trimmed.length() > 2 && trimmed.startsWith("<") && trimmed.endsWith(">")
                    && trimmed.indexOf('<', 1) < 0) {
                Object structured = nodeEngine.resolveStructuredValue(trimmed.substring(1, trimmed.length() - 1),
                        definition, context);
                if (structured != null) {
                    return structured;
                }
            }
            return nodeEngine.resolveText(string, definition, context);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> result.put(String.valueOf(key),
                    resolveValue(nestedValue, definition, context, nodeEngine)));
            return Map.copyOf(result);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>();
            for (Object element : list) {
                result.add(resolveValue(element, definition, context, nodeEngine));
            }
            return List.copyOf(result);
        }
        return value;
    }
}
