package org.qiuhua.server.module.itemlib.render;

import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.furniture.FurnitureComponent;
import org.qiuhua.server.module.furniture.FurnitureData;
import org.qiuhua.server.module.furniture.FurnitureDataCodec;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;

/**
 * 将家具组件写入物品。
 */
public class FurnitureComponentRenderer {

    /**
     * 将家具组件写入物品。
     *
     * @param itemStack 原始物品
     * @param definition 物品定义
     * @param context 节点解析上下文
     * @return 写入后的物品
     */
    public ItemStack render(ItemStack itemStack, ItemDefinition definition, NodeResolutionContext context) {
        if (context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY) {
            return itemStack;
        }
        FurnitureComponent furniture = definition.getFurniture();
        return FurnitureDataCodec.write(itemStack,
                furniture == null ? null : new FurnitureData(1, furniture.getId()));
    }

    /**
     * 将家具组件写入物品构建器。
     *
     * @param builder 物品构建器
     * @param definition 物品定义
     */
    public void render(ItemStack.Builder builder, ItemDefinition definition) {
        FurnitureComponent furniture = definition.getFurniture();
        FurnitureDataCodec.write(builder, furniture == null ? null : new FurnitureData(1, furniture.getId()));
    }
}
