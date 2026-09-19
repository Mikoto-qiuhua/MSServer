package org.qiuhua.server.module.itemlib.render;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.text.Component;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.relic.RelicComponent;
import org.qiuhua.server.module.relic.RelicDataCodec;
import org.qiuhua.server.module.relic.RelicEffectData;
import org.qiuhua.server.module.relic.RelicEffectEntry;
import org.qiuhua.server.utils.StringUtils;

/**
 * 将遗物组件写入物品。
 * <p>解析每条效果的描述文本并写入 {@code relic_data}，同时把描述逐条追加到工具提示；
 * 空组件追加一条占位文案。</p>
 */
public class RelicComponentRenderer {

    /** 空组件的占位文案。 */
    private static final String EMPTY_PLACEHOLDER = "§8[空遗物]";

    /**
     * 将遗物组件写入物品。
     *
     * @param itemStack 原始物品（已渲染名称与主 Lore）
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @return 写入后的物品
     */
    public ItemStack render(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context,
                            NodeEngine nodeEngine) {
        RelicComponent relic = definition.getRelic();
        if (relic == null || itemStack == null) {
            return itemStack;
        }
        List<RelicEffectEntry> resolved = resolve(relic, definition, context, nodeEngine);
        boolean displayOnly = context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY;
        ItemStack result = itemStack;
        if (!displayOnly) {
            result = RelicDataCodec.write(result, new RelicEffectData(1, resolved));
        }
        return appendLore(result, resolved);
    }

    private List<RelicEffectEntry> resolve(RelicComponent relic, ItemDefinition definition,
                                           NodeResolutionContext context, NodeEngine nodeEngine) {
        List<RelicEffectEntry> result = new ArrayList<>();
        for (RelicEffectEntry entry : relic.getEntries()) {
            List<String> description = entry.getDescription().stream()
                    .map(line -> nodeEngine.resolveText(line, definition, context))
                    .toList();
            result.add(new RelicEffectEntry(entry.getId(), description));
        }
        return List.copyOf(result);
    }

    private ItemStack appendLore(ItemStack item, List<RelicEffectEntry> entries) {
        if (entries.isEmpty()) {
            return appendLine(item, EMPTY_PLACEHOLDER);
        }
        ItemStack result = item;
        for (RelicEffectEntry entry : entries) {
            for (String line : entry.getDescription()) {
                result = appendLine(result, line);
            }
        }
        return result;
    }

    private ItemStack appendLine(ItemStack item, String line) {
        List<Component> lines = item.getLore() == null ? new ArrayList<>() : new ArrayList<>(item.getLore());
        for (String expandedLine : line.replace("\\n", "\n").split("\n", -1)) {
            lines.add(StringUtils.stringToComponent(expandedLine));
        }
        return item.withLore(lines);
    }
}