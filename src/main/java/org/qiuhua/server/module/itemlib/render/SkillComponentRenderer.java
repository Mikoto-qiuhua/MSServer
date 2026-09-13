package org.qiuhua.server.module.itemlib.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.skill.SkillComponent;
import org.qiuhua.server.module.skill.SkillData;
import org.qiuhua.server.module.skill.SkillDataCodec;

/**
 * 将技能组件写入物品。
 */
public class SkillComponentRenderer {

    /**
     * 将技能组件写入物品。
     *
     * @param itemStack 原始物品
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @return 写入后的物品
     */
    public ItemStack render(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context,
                            NodeEngine nodeEngine) {
        SkillData skillData = resolveSkillData(itemStack, definition, context, nodeEngine);
        if (context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY) {
            return itemStack;
        }
        return SkillDataCodec.write(itemStack, skillData);
    }

    /**
     * 将技能组件写入物品构建器。
     *
     * @param builder 物品构建器
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     */
    public void render(ItemStack.Builder builder, ItemDefinition definition, NodeResolutionContext context,
                       NodeEngine nodeEngine) {
        SkillDataCodec.write(builder, resolveSkillData(null, definition, context, nodeEngine));
    }

    private SkillData resolveSkillData(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context,
                                       NodeEngine nodeEngine) {
        SkillComponent skill = definition.getSkill();
        boolean displayOnly = context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY;
        if (skill == null) {
            context.getRuntimeValues().put("skill.description", "");
            if (context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH && !displayOnly) {
                context.getRefreshResult().setSkillMetaDefaultValues(Map.of());
                context.getRefreshResult().setSkillMetaCurrentValues(Map.of());
            }
            return null;
        }
        Map<String, Object> meta;
        Map<String, Object> newDefaults = resolveMeta(skill.getMeta(), definition, context, nodeEngine);
        if (context.getParseMode() == NodeResolutionContext.ParseMode.CREATE
                || context.getParseMode() == NodeResolutionContext.ParseMode.PACK) {
            meta = newDefaults;
            context.getRefreshResult().setSkillMetaDefaultValues(newDefaults);
        }else if (displayOnly) {
            SkillData previous = SkillDataCodec.read(itemStack);
            meta = previous == null ? newDefaults : previous.getMeta();
        }else {
            ItemData itemData = context.getItemData();
            SkillData previous = SkillDataCodec.read(itemStack);
            Map<String, Object> oldDefaults = itemData == null ? Map.of() : itemData.getSkillMetaDefaultValues();
            Map<String, Object> external = itemData == null ? Map.of() : itemData.getSkillMetaCurrentValues();
            Map<String, Object> actual = previous == null ? Map.of() : previous.getMeta();
            boolean reset = context.getRefreshMode() == ItemUpdatePolicy.RESET_EXTERNAL
                    || context.getRefreshMode() == ItemUpdatePolicy.REBUILD
                    || context.getParseMode() == NodeResolutionContext.ParseMode.REROLL;
            MergeUtils.MergeResult merge = MergeUtils.mergeStructured(oldDefaults, newDefaults, external, actual, reset);
            meta = merge.getActual();
            context.getRefreshResult().setSkillMetaDefaultValues(newDefaults);
            context.getRefreshResult().setSkillMetaCurrentValues(merge.getExternal());
        }
        meta.forEach((key, value) -> context.getRuntimeValues().put("skill." + key, String.valueOf(value)));
        List<String> description = skill.getDescription().stream()
                .map(line -> nodeEngine.resolveText(line, definition, context)).toList();
        context.getRuntimeValues().put("skill.description", String.join("\n", description));
        return new SkillData(1, skill.getSkillId(), meta, description);
    }

    private Map<String, Object> resolveMeta(Map<String, Object> meta, ItemDefinition definition,
                                            NodeResolutionContext context, NodeEngine nodeEngine) {
        Map<String, Object> result = new LinkedHashMap<>();
        meta.forEach((key, value) -> result.put(key, resolveValue(value, definition, context, nodeEngine)));
        return result;
    }

    private Object resolveValue(Object value, ItemDefinition definition, NodeResolutionContext context,
                                NodeEngine nodeEngine) {
        if (value instanceof String string) {
            return toNumericValue(nodeEngine.resolveText(string, definition, context));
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

    /**
     * 将纯数字文本转换为数字类型，保持 meta 值与外部修改 API 的类型一致。
     *
     * @param value 解析后的文本
     * @return 数字值，非纯数字时返回原文本
     */
    private static Object toNumericValue(String value) {
        String trimmed = value.trim();
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException ignored) {
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException ignored) {
        }
        try {
            return Double.parseDouble(trimmed);
        } catch (NumberFormatException ignored) {
        }
        return value;
    }
}
