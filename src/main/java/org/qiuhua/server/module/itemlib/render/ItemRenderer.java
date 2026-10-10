package org.qiuhua.server.module.itemlib.render;

import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.qiuhua.server.module.itemlib.ItemBuildContext;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemDataCodec;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;

/**
 * 将物品定义渲染为物品实例。
 */
public class ItemRenderer {

    /** 名称与 Lore 渲染器。 */
    private final ItemComponentRenderer itemComponentRenderer;

    /** 原版组件渲染器。 */
    private final VanillaComponentRenderer vanillaComponentRenderer;

    /** 家具组件渲染器。 */
    private final FurnitureComponentRenderer furnitureComponentRenderer;

    /** 技能组件渲染器。 */
    private final SkillComponentRenderer skillComponentRenderer;

    /** 属性渲染器。 */
    private final ItemAttributeRenderer itemAttributeRenderer;

    /** 附魔组件渲染器。 */
    private final EnchantmentComponentRenderer enchantmentComponentRenderer;

    /**
     * 创建物品渲染器。
     */
    public ItemRenderer() {
        this.itemComponentRenderer = new ItemComponentRenderer();
        this.vanillaComponentRenderer = new VanillaComponentRenderer();
        this.furnitureComponentRenderer = new FurnitureComponentRenderer();
        this.skillComponentRenderer = new SkillComponentRenderer();
        this.itemAttributeRenderer = new ItemAttributeRenderer();
        this.enchantmentComponentRenderer = new EnchantmentComponentRenderer();
    }

    /**
     * 渲染物品定义。
     *
     * @param definition 物品定义
     * @param buildContext 物品构建上下文
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @return 渲染后的物品
     */
    public ItemStack render(ItemDefinition definition, ItemBuildContext buildContext, NodeResolutionContext context,
                            NodeEngine nodeEngine) {
        return render(definition, buildContext, context, nodeEngine, null);
    }

    /**
     * 基于已有物品渲染物品定义。
     *
     * @param definition 物品定义
     * @param buildContext 物品构建上下文
     * @param context 节点解析上下文
     * @param nodeEngine 节点解析引擎
     * @param baseItemStack 原始物品
     * @return 渲染后的物品
     */
    public ItemStack render(ItemDefinition definition, ItemBuildContext buildContext, NodeResolutionContext context,
                            NodeEngine nodeEngine, ItemStack baseItemStack) {
        Material material = Material.fromKey("minecraft:" + definition.getMaterial().toLowerCase());
        if (material == null) {
            return ItemStack.AIR;
        }
        if (baseItemStack == null) {
            return renderNewItem(material, definition, buildContext, context, nodeEngine);
        }
        ItemStack result = baseItemStack.withMaterial(material).withAmount(buildContext.getAmount());
        result = vanillaComponentRenderer.render(result, definition, context, nodeEngine);
        result = furnitureComponentRenderer.render(result, definition, context);
        result = skillComponentRenderer.render(result, definition, context, nodeEngine);
        result = itemAttributeRenderer.render(result, definition, context, nodeEngine);
        result = enchantmentComponentRenderer.render(result, definition, context, nodeEngine);
        result = itemComponentRenderer.render(result, definition, context, nodeEngine);
        if (context.getParseMode() == NodeResolutionContext.ParseMode.REFRESH
                && context.getRefreshMode() == ItemUpdatePolicy.DISPLAY_ONLY) {
            // 仅更新定义哈希，保留原有节点、组件默认值、覆盖值和刷新策略。
            ItemData previous = buildContext.getItemData();
            return ItemManager.withItemData(result, new ItemData(previous.getItemId(),
                    definition.getDefinitionHash(), previous.getUpdatePolicy(),
                    previous.getDefaultValues(), previous.getCurrentValues(),
                    previous.getSkillMetaDefaultValues(), previous.getSkillMetaCurrentValues(),
                    previous.getNbtDefaultValues(), previous.getNbtCurrentValues(),
                    previous.getAttributeDefaultValues(), previous.getEnchantmentDefaultValues(),
                    previous.getCreatedAt()));
        }
        return ItemManager.withItemData(result, createItemData(definition, buildContext, context));
    }

    private ItemStack renderNewItem(Material material, ItemDefinition definition, ItemBuildContext buildContext,
                                    NodeResolutionContext context, NodeEngine nodeEngine) {
        ItemStack.Builder builder = ItemStack.builder(material).amount(buildContext.getAmount());
        vanillaComponentRenderer.render(builder, definition, context, nodeEngine);
        furnitureComponentRenderer.render(builder, definition);
        skillComponentRenderer.render(builder, definition, context, nodeEngine);
        itemAttributeRenderer.render(builder, definition, context, nodeEngine);
        enchantmentComponentRenderer.render(builder, definition, context, nodeEngine);
        itemComponentRenderer.render(builder, definition, context, nodeEngine);
        ItemDataCodec.write(builder, createItemData(definition, buildContext, context));
        return builder.build();
    }

    private ItemData createItemData(ItemDefinition definition, ItemBuildContext buildContext,
                                    NodeResolutionContext context) {
        ItemData previous = buildContext.getItemData();
        NodeResolutionContext.RefreshResult refreshResult = context.getRefreshResult();
        return new ItemData(definition.getId(), definition.getDefinitionHash(),
                definition.getUpdatePolicy().name(), context.getDefaultValues(), context.getCurrentValues(),
                refreshResult.getSkillMetaDefaultValues(), refreshResult.getSkillMetaCurrentValues(),
                refreshResult.getNbtDefaultValues(), refreshResult.getNbtCurrentValues(),
                refreshResult.getAttributeDefaultValues(), refreshResult.getEnchantmentDefaultValues(),
                previous == null ? (definition.isRecordCreatedAt()
                && context.getParseMode() != NodeResolutionContext.ParseMode.PACK ? System.currentTimeMillis() : null)
                        : previous.getCreatedAt());
    }
}
