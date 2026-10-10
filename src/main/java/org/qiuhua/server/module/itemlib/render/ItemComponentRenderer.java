package org.qiuhua.server.module.itemlib.render;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.text.Component;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.utils.StringUtils;

/**
 * 渲染物品名称和 Lore 组件。
 */
public class ItemComponentRenderer {

    /**
     * 渲染名称与 Lore。
     *
     * @param itemStack 原始物品
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @return 渲染后的物品
     */
    public ItemStack render(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context,
                            NodeEngine nodeEngine) {
        ItemStack result = itemStack;
        if (!definition.getName().isEmpty()) {
            result = result.withCustomName(StringUtils.stringToComponent(
                    nodeEngine.resolveText(definition.getName(), definition, context)));
        } else {
            result = result.without(DataComponents.CUSTOM_NAME);
        }
        List<Component> lore = new ArrayList<>();
        for (String line : definition.getLore()) {
            String value = nodeEngine.resolveText(line, definition, context).replace("\\n", "\n");
            for (String expandedLine : value.split("\n", -1)) {
                lore.add(StringUtils.stringToComponent(expandedLine));
            }
        }
        return lore.isEmpty() ? result.without(DataComponents.LORE) : result.withLore(lore);
    }

    /**
     * 将名称与 Lore 写入物品构建器。
     *
     * @param builder 物品构建器
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     */
    public void render(ItemStack.Builder builder, ItemDefinition definition, NodeResolutionContext context,
                       NodeEngine nodeEngine) {
        if (!definition.getName().isEmpty()) {
            builder.customName(StringUtils.stringToComponent(
                    nodeEngine.resolveText(definition.getName(), definition, context)));
        } else {
            builder.remove(DataComponents.CUSTOM_NAME);
        }
        List<Component> lore = new ArrayList<>();
        for (String line : definition.getLore()) {
            String value = nodeEngine.resolveText(line, definition, context).replace("\\n", "\n");
            for (String expandedLine : value.split("\n", -1)) {
                lore.add(StringUtils.stringToComponent(expandedLine));
            }
        }
        if(!lore.isEmpty()){
            builder.lore(lore);
        } else {
            builder.remove(DataComponents.LORE);
        }
    }

}
