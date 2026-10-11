package org.qiuhua.server.module.itemlib;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.TooltipDisplay;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.module.attribute.AttributeNBTData;
import org.qiuhua.server.module.itemlib.command.ItemLibCommand;
import org.qiuhua.server.module.itemlib.config.GlobalSectionsFileConfig;
import org.qiuhua.server.module.itemlib.config.ItemConfig;
import org.qiuhua.server.module.itemlib.config.ItemsFileConfig;
import org.qiuhua.server.module.itemlib.node.NodeEngine;
import org.qiuhua.server.module.itemlib.node.NodeDefinition;
import org.qiuhua.server.module.itemlib.node.NodeResolutionContext;
import org.qiuhua.server.module.itemlib.render.ItemRenderer;
import org.qiuhua.server.module.itemlib.ui.ItemMainUi;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.skill.SkillData;
import org.qiuhua.server.module.skill.SkillDataCodec;
import org.qiuhua.server.utils.TagMapToNbtConverter;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 物品库的物品实例数据门面。
 */
public class ItemManager {

    /**
     * 已加载的物品定义。
     */
    public static final Map<String, ItemDefinition> items = new LinkedHashMap<>();

    /**
     * 已编译的全局节点定义。
     */
    public static final Map<String, NodeDefinition> globalSections = new LinkedHashMap<>();

    /**
     * 按文件名（包含 .yml）保存的全局节点，保留文件内部的定义与顺序。
     */
    public static final Map<String, Map<String, NodeDefinition>> globalSectionFiles = new LinkedHashMap<>();

    /**
     * 按物品配置顺序展开全局节点导入，后面的同名节点覆盖前面的定义。
     *
     * <p>只有 .yml 结尾按文件导入，其余按全局节点 ID 查找；覆盖节点移到最后一次导入的位置。
     * 未知节点保留空定义以沿用节点引擎的未知节点策略，未知文件单独记录警告。</p>
     *
     * @param definition 物品定义
     * @return 不可修改且保留导入顺序的节点映射
     */
    public static Map<String, NodeDefinition> resolveImportedGlobalSections(ItemDefinition definition) {
        Map<String, NodeDefinition> result = new LinkedHashMap<>();
        for (String reference : definition.getGlobalSections()) {
            if (reference.endsWith(".yml")) {
                Map<String, NodeDefinition> fileNodes = findGlobalSectionFile(reference);
                if (fileNodes == null) {
                    MSLogger.warn("物品库物品 {} 的 global_sections 引用文件 itemlib/globalsections/{} 不存在",
                            definition.getId(), reference);
                    continue;
                }
                fileNodes.forEach((id, node) -> {
                    result.remove(id);
                    result.put(id, node);
                });
            } else {
                result.remove(reference);
                result.put(reference, globalSections.get(reference));
            }
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<String, NodeDefinition> findGlobalSectionFile(String reference) {
        Map<String, NodeDefinition> exact = globalSectionFiles.get(reference);
        if (exact != null) {
            return exact;
        }
        String normalized = reference.endsWith(".yml")
                ? reference.substring(0, reference.length() - 4) : reference;
        for (Map.Entry<String, Map<String, NodeDefinition>> entry : globalSectionFiles.entrySet()) {
            String key = entry.getKey().endsWith(".yml")
                    ? entry.getKey().substring(0, entry.getKey().length() - 4) : entry.getKey();
            if (key.equalsIgnoreCase(normalized)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 物品节点解析引擎。
     */
    private static final NodeEngine NODE_ENGINE = new NodeEngine();

    /**
     * 物品渲染器。
     */
    private static final ItemRenderer ITEM_RENDERER = new ItemRenderer();

    /**
     * 填充用的透明物品
     */
    public static ItemStack fillItem;

    /**
     * 初始化物品库配置。
     */
    public static void init() {
        ConfigManager.loadConfig("itemlib", "config", new ItemConfig());
        ConfigManager.loadConfig("itemlib", "global-sections", new GlobalSectionsFileConfig());
        ConfigManager.loadConfig("itemlib", "items", new ItemsFileConfig());
        ConfigManager.loadConfig("itemlib", "ui", new ItemMainUi());
        new ItemLibCommand();

        //这里设置一个占位物品
        ItemStack.Builder builder = ItemStack.builder(Material.PAPER);
        //设置物品id
        builder.setTag(Tag.String("itemId"), "fillItem");
        //设置最大堆叠
        builder.maxStackSize(1);
        //设置是否隐藏tip
        builder.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(true, Set.of()));
        builder.setTag(Tag.String("TOOLTIP_DISPLAY"), "true");
        builder.setTag(Tag.String("icon"), "fillItem"); //AX的透明物品图标
        fillItem = builder.build();
    }

    /**
     * 判断物品定义是否存在。
     *
     * @param itemId 物品 ID
     * @return 是否存在
     */
    public static boolean contains(String itemId) {
        return itemId != null && items.containsKey(itemId);
    }

    /**
     * 获取物品定义。
     *
     * @param itemId 物品 ID
     * @return 物品定义，不存在时返回 null
     */
    @Nullable
    public static ItemDefinition getDefinition(String itemId) {
        return itemId == null ? null : items.get(itemId);
    }


    /**
     * 按默认数量创建物品。
     *
     * @param itemId 物品 ID
     * @return 创建后的物品堆列表
     */
    public static List<ItemStack> create(String itemId) {
        return create(itemId, 1, null);
    }

    /**
     * 按指定数量创建物品。
     *
     * @param itemId 物品 ID
     * @param amount 物品数量
     * @return 创建后的物品堆列表
     */
    public static List<ItemStack> create(String itemId, int amount, RPGPlayer rpgPlayer) {
        return create(itemId, new ItemBuildContext(itemId, amount, rpgPlayer, Map.of(), null, null, NodeResolutionContext.ParseMode.CREATE));
    }

    /**
     * 按指定节点数据创建物品。
     *
     * @param itemId 物品 ID
     * @param amount 物品数量
     * @param rpgPlayer 角色玩家
     * @param data 节点覆盖数据，键为节点 ID，值为节点数据
     * @return 创建后的物品堆列表
     */
    public static List<ItemStack> create(String itemId, int amount, RPGPlayer rpgPlayer,
                                         Map<String, String> data) {
        ItemDefinition definition = resolveDefinition(itemId);
        if (definition == null) {
            MSLogger.warn("物品库未找到物品 {}", itemId);
            return List.of();
        }
        ItemData itemData = new ItemData(definition.getId(), definition.getDefinitionHash(),
                definition.getUpdatePolicy().name(), Map.of(), data, Map.of(), Map.of(),
                Map.of(), Map.of(), Map.of(), Map.of(), null);
        return create(itemId, new ItemBuildContext(itemId, amount, rpgPlayer, Map.of(), null,
                itemData, NodeResolutionContext.ParseMode.CREATE));
    }

    /**
     * 异步创建不依赖玩家状态的物品。
     *
     * <p>该方法只适用于配置节点、临时变量和随机数等纯内存生成逻辑，完成后的背包、实体或网络操作仍必须回到主线程执行。</p>
     *
     * @param itemId 物品 ID
     * @return 异步创建结果
     */
    public static CompletableFuture<List<ItemStack>> createAsync(String itemId) {
        return createAsync(itemId, 1, null);
    }

    /**
     * 异步创建不依赖玩家状态的指定数量物品。
     *

     *
     * @param itemId 物品 ID
     * @param amount 物品数量
     * @return 异步创建结果
     */
    public static CompletableFuture<List<ItemStack>> createAsync(String itemId, int amount, RPGPlayer rpgPlayer) {
        return createAsync(itemId, new ItemBuildContext(itemId, amount, rpgPlayer, Map.of(), null, null, NodeResolutionContext.ParseMode.CREATE));
    }

    /**
     * 使用构建上下文异步创建物品。
     *
     *
     * @param itemId 物品 ID
     * @param buildContext 物品构建上下文
     * @return 异步创建结果
     */
    public static CompletableFuture<List<ItemStack>> createAsync(String itemId, ItemBuildContext buildContext) {
        return CompletableFuture.supplyAsync(() -> create(itemId, buildContext));
    }

    /**
     * 按构建上下文创建物品。
     *
     * @param itemId 物品 ID
     * @param buildContext 物品构建上下文
     * @return 创建后的物品堆列表
     */
    public static List<ItemStack> create(String itemId, ItemBuildContext buildContext) {
        ItemDefinition definition = resolveDefinition(itemId);
        if (definition == null) {
            MSLogger.warn("物品库未找到物品 {}", itemId);
            return List.of();
        }
        if (buildContext == null || buildContext.getAmount() < 1) {
            MSLogger.warn("物品库物品 {} 的创建数量无效", itemId);
            return List.of();
        }
        if (!definition.isRequiresNodeResolution() && !definition.isRecordCreatedAt()) {
            ItemStack defaultItemStack = definition.getDefaultItemStack();
            return splitStacks(defaultItemStack, buildContext.getAmount());
        }
        List<ItemStack> result = new ArrayList<>();
        for (int index = 0; index < buildContext.getAmount(); index++) {
            ItemBuildContext singleContext = new ItemBuildContext(definition.getId(), 1, buildContext.getPlayer(),
                    buildContext.getVariables(), buildContext.getRandom(), buildContext.getItemData(),
                    buildContext.getParseMode());
            addStack(result, createSingle(definition, singleContext));
        }
        return List.copyOf(result);
    }

    /**
     * 编译默认物品。
     *
     * @param definition 已编译物品定义
     * @return 默认物品
     */
    public static ItemStack compileDefaultItem(ItemDefinition definition) {
        ItemBuildContext buildContext = new ItemBuildContext(definition.getId(), 1, null, Map.of(), null, null, NodeResolutionContext.ParseMode.PACK);
        return ITEM_RENDERER.render(definition, buildContext, createNodeContext(buildContext), NODE_ENGINE);
    }

    private static ItemDefinition resolveDefinition(String itemId) {
        ItemDefinition definition = getDefinition(itemId);
        if (definition == null) {
            return null;
        }
        Set<String> resolvedIds = new HashSet<>();
        while (definition.getDeprecated() != null) {
            if (!resolvedIds.add(definition.getId())) {
                MSLogger.warn("物品库弃用物品重定向存在循环: {}", String.join(" -> ", resolvedIds));
                return null;
            }
            ItemDefinition targetDefinition = getDefinition(definition.getDeprecated());
            if (targetDefinition == null) {
                MSLogger.warn("物品库弃用物品 {} 的重定向目标 {} 不存在", definition.getId(), definition.getDeprecated());
                return null;
            }
            definition = targetDefinition;
        }
        return definition;
    }

    private static ItemStack createSingle(ItemDefinition definition, ItemBuildContext buildContext) {
        NodeResolutionContext context = createNodeContext(buildContext);
        if (definition.isRequiresNodeResolution()) {
            resolveNamedNodes(definition, context);
        }
        return ITEM_RENDERER.render(definition, buildContext, context, NODE_ENGINE);
    }

    private static List<ItemStack> splitStacks(ItemStack itemStack, int amount) {
        List<ItemStack> result = new ArrayList<>();
        int remaining = amount;
        while (remaining > 0) {
            int stackAmount = Math.min(remaining, itemStack.maxStackSize());
            result.add(itemStack.withAmount(stackAmount));
            remaining -= stackAmount;
        }
        return List.copyOf(result);
    }

    private static void addStack(List<ItemStack> itemStacks, ItemStack itemStack) {
        if (itemStack.isAir()) {
            itemStacks.add(itemStack);
            return;
        }
        for (int index = 0; index < itemStacks.size(); index++) {
            ItemStack existingItemStack = itemStacks.get(index);
            if (existingItemStack.isSimilar(itemStack) && existingItemStack.amount() < existingItemStack.maxStackSize()) {
                itemStacks.set(index, existingItemStack.withAmount(existingItemStack.amount() + 1));
                return;
            }
        }
        itemStacks.add(itemStack);
    }

    /**
     * 获取物品实例数据。
     *
     * @param itemStack 物品
     * @return 实例数据，不存在时返回 null
     */
    public static ItemData getItemData(ItemStack itemStack) {
        return ItemDataCodec.read(itemStack);
    }

    /**
     * 获取物品库 ID。
     *
     * @param itemStack 物品
     * @return 物品 ID，不存在时返回 null
     */
    @Nullable
    public static String getItemId(ItemStack itemStack) {
        ItemData itemData = getItemData(itemStack);
        return itemData == null ? null : itemData.getItemId();
    }

    /**
     * 写入物品实例数据并返回新物品。
     *
     * @param itemStack 物品
     * @param itemData 实例数据
     * @return 新物品
     */
    public static ItemStack withItemData(ItemStack itemStack, ItemData itemData) {
        return ItemDataCodec.write(itemStack, itemData);
    }

    /**
     * 设置技能 meta 字段（外部修改）并返回新物品。
     *
     * <p>原子更新技能实际数据与 item_data 覆盖记录，刷新时覆盖值优先于配置默认值。</p>
     *
     * @param itemStack 物品
     * @param key meta 字段键
     * @param value meta 字段值
     * @return 新物品
     */
    public static ItemStack setSkillMetaValue(ItemStack itemStack, String key, Object value) {
        ItemData itemData = getItemData(itemStack);
        SkillData skillData = SkillDataCodec.read(itemStack);
        if (itemData == null || key == null || value == null || skillData == null) {
            return itemStack;
        }
        Map<String, Object> meta = new LinkedHashMap<>(skillData.getMeta());
        meta.put(key, value);
        Map<String, Object> skillMetaCurrent = new LinkedHashMap<>(itemData.getSkillMetaCurrentValues());
        skillMetaCurrent.put(key, value);
        ItemStack result = SkillDataCodec.write(itemStack,
                new SkillData(skillData.getSchemaVersion(), skillData.getSkillId(), meta, skillData.getDescription()));
        return withItemData(result, copyWith(itemData, null, skillMetaCurrent, null));
    }

    /**
     * 删除技能 meta 字段（外部删除，恢复默认）并返回新物品。
     *
     * <p>原子更新技能实际数据与 item_data 覆盖记录，下次刷新时配置默认值会补回该字段。</p>
     *
     * @param itemStack 物品
     * @param key meta 字段键
     * @return 新物品
     */
    public static ItemStack removeSkillMetaValue(ItemStack itemStack, String key) {
        ItemData itemData = getItemData(itemStack);
        SkillData skillData = SkillDataCodec.read(itemStack);
        if (itemData == null || key == null || skillData == null) {
            return itemStack;
        }
        Map<String, Object> meta = new LinkedHashMap<>(skillData.getMeta());
        meta.remove(key);
        Map<String, Object> skillMetaCurrent = new LinkedHashMap<>(itemData.getSkillMetaCurrentValues());
        skillMetaCurrent.remove(key);
        ItemStack result = SkillDataCodec.write(itemStack,
                new SkillData(skillData.getSchemaVersion(), skillData.getSkillId(), meta, skillData.getDescription()));
        return withItemData(result, copyWith(itemData, null, skillMetaCurrent, null));
    }

    /**
     * 设置自定义 NBT 键值（外部修改）并返回新物品。
     *
     * <p>原子更新 CUSTOM_DATA 实际数据与 item_data 覆盖记录，刷新时覆盖值优先于配置默认值。</p>
     *
     * @param itemStack 物品
     * @param key NBT 键
     * @param value NBT 值
     * @return 新物品
     */
    public static ItemStack setCustomNbtValue(ItemStack itemStack, String key, Object value) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null || key == null || value == null) {
            return itemStack;
        }
        Map<String, Object> nbtCurrent = new LinkedHashMap<>(itemData.getNbtCurrentValues());
        nbtCurrent.put(key, value);
        Map<String, Object> actual = TagMapToNbtConverter.getItemTagMap(itemStack);
        actual.put(key, value);
        ItemStack result = TagMapToNbtConverter.convertTagMapToItem(itemStack, actual);
        return withItemData(result, copyWith(itemData, null, null, nbtCurrent));
    }

    /**
     * 删除自定义 NBT 键（外部删除，恢复默认）并返回新物品。
     *
     * @param itemStack 物品
     * @param key NBT 键
     * @return 新物品
     */
    public static ItemStack removeCustomNbtValue(ItemStack itemStack, String key) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null || key == null) {
            return itemStack;
        }
        Map<String, Object> nbtCurrent = new LinkedHashMap<>(itemData.getNbtCurrentValues());
        nbtCurrent.remove(key);
        Map<String, Object> actual = TagMapToNbtConverter.getItemTagMap(itemStack);
        actual.remove(key);
        ItemStack result = TagMapToNbtConverter.convertTagMapToItem(itemStack, actual);
        return withItemData(result, copyWith(itemData, null, null, nbtCurrent));
    }

    /**
     * 在物品上追加一条外部属性并返回新物品。
     *
     * <p>外部属性以新 UUID 写入，不在默认列表中，刷新时保留。</p>
     *
     * @param itemStack 物品
     * @param attributeData 属性数据
     * @return 新物品
     */
    public static ItemStack addExternalAttribute(ItemStack itemStack, AttributeNBTData attributeData) {
        return AttributeManager.addAttributeToItem(itemStack, attributeData);
    }

    /**
     * 修改物品上指定 UUID 的外部属性并返回新物品。
     *
     * @param itemStack 物品
     * @param uuid 属性 UUID
     * @param attributeData 新的属性数据
     * @return 新物品
     */
    public static ItemStack modifyExternalAttribute(ItemStack itemStack, String uuid, AttributeNBTData attributeData) {
        return AttributeManager.modifyAttributeOnItem(itemStack, uuid, attributeData);
    }

    /**
     * 删除物品上指定 UUID 的属性并返回新物品。
     *
     * <p>删除同步清除外部修改，后续刷新不会恢复该属性。</p>
     *
     * @param itemStack 物品
     * @param uuid 属性 UUID
     * @return 新物品
     */
    public static ItemStack removeExternalAttribute(ItemStack itemStack, String uuid) {
        return AttributeManager.removeAttributeFromItem(itemStack, uuid);
    }

    /**
     * 刷新物品（按物品保存的刷新模式执行）。
     *
     * @param itemStack 物品
     * @return 刷新后的物品
     */
    public static ItemStack refresh(ItemStack itemStack, RPGPlayer rpgPlayer) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null) {
            return itemStack == null ? ItemStack.AIR : itemStack;
        }
        ItemUpdatePolicy mode = Objects.requireNonNullElse(ItemUpdatePolicy.parse(itemData.getUpdatePolicy()), ItemUpdatePolicy.PRESERVE_DATA);
        return refresh(itemStack, rpgPlayer, mode);
    }

    /**
     * 显式按指定刷新模式刷新物品。
     *
     * <p>不受定义哈希变化限制，任何时刻均可执行；刷新失败时保留原物品并记录错误。</p>
     *
     * @param itemStack 物品
     * @param rpgPlayer 刷新物品时需要的玩家对象
     * @param mode 刷新模式
     * @return 刷新后的物品
     */
    public static ItemStack refresh(ItemStack itemStack, RPGPlayer rpgPlayer, ItemUpdatePolicy mode) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null) {
            return itemStack == null ? ItemStack.AIR : itemStack;
        }
        ItemUpdatePolicy refreshMode = mode == null ? ItemUpdatePolicy.PRESERVE_DATA : mode;
        try {
            return rebuild(itemStack, itemData, NodeResolutionContext.ParseMode.REFRESH, refreshMode, rpgPlayer);
        } catch (RuntimeException exception) {
            MSLogger.error("物品库物品 {} 刷新失败 {}", exception, itemData.getItemId(), exception.getMessage());
            return itemStack;
        }
    }

    /**
     * 按实例刷新策略检查并更新物品。
     *
     * <p>仅在定义哈希变化时触发，按最新配置的刷新模式执行；NONE 跳过自动刷新。</p>
     *
     * @param itemStack 物品
     * @param rpgPlayer 刷新物品时需要的玩家对象
     * @return 检查后的物品
     */
    public static ItemStack updateIfNeeded(ItemStack itemStack, RPGPlayer rpgPlayer) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null) {
            return itemStack == null ? ItemStack.AIR : itemStack;
        }
        ItemDefinition definition = resolveDefinition(itemData.getItemId());
        if (definition == null) {
            return itemStack;
        }
        if (!definition.getId().equals(itemData.getItemId())) {
            return refresh(itemStack, rpgPlayer, ItemUpdatePolicy.REBUILD);
        }
        if (definition.getDefinitionHash().equals(itemData.getDefinitionHash())) {
            return itemStack;
        }
        ItemUpdatePolicy updatePolicy = definition.getUpdatePolicy();
        if (updatePolicy == ItemUpdatePolicy.NONE) {
            return itemStack;
        }
        return refresh(itemStack, rpgPlayer, updatePolicy);
    }

    /**
     * 异步按实例刷新策略检查并更新物品。
     *
     * @param itemStack 物品
     * @return 异步更新结果
     */
    public static CompletableFuture<ItemStack> updateIfNeededAsync(ItemStack itemStack, RPGPlayer rpgPlayer) {
        return CompletableFuture.supplyAsync(() -> updateIfNeeded(itemStack, rpgPlayer));
    }

    /**
     * 异步按实例刷新策略检查并更新物品列表。
     *
     * <p>返回列表保持输入顺序和长度，非物品库物品会原样保留。</p>
     *
     * @param itemStacks 待更新物品列表
     * @return 异步更新结果
     */
    public static CompletableFuture<List<ItemStack>> updateIfNeededAsync(List<ItemStack> itemStacks, RPGPlayer rpgPlayer) {
        List<ItemStack> input = List.copyOf(itemStacks == null ? List.of() : itemStacks);
        return CompletableFuture.supplyAsync(() -> input.stream().map(itemStack -> {
            return ItemManager.updateIfNeeded(itemStack, rpgPlayer);
        }).toList());
    }

    /**
     * 重新骰定物品默认节点值。
     *
     * @param itemStack 物品
     * @return 重骰后的物品
     */
    public static ItemStack reroll(ItemStack itemStack, RPGPlayer rpgPlayer) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null) {
            return itemStack == null ? ItemStack.AIR : itemStack;
        }
        return rebuild(itemStack, itemData, NodeResolutionContext.ParseMode.REROLL, ItemUpdatePolicy.REBUILD, rpgPlayer);
    }

    /**
     * 获取物品的当前覆盖值。
     *
     * @param itemStack 物品
     * @param key 节点键
     * @return 当前值，不存在时返回 null
     */
    public static String getCurrentValue(ItemStack itemStack, String key) {
        ItemData itemData = getItemData(itemStack);
        return itemData == null || key == null ? null : itemData.getCurrentValues().get(key);
    }

    /**
     * 设置物品的当前覆盖值并返回新物品。
     *
     * @param itemStack 物品
     * @param key 节点键
     * @param value 覆盖值
     * @return 新物品
     */
    public static ItemStack withCurrentValue(ItemStack itemStack, String key, String value) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null || key == null || value == null) {
            return itemStack == null ? ItemStack.AIR : itemStack;
        }
        Map<String, String> currentValues = new LinkedHashMap<>(itemData.getCurrentValues());
        currentValues.put(key, value);
        return withItemData(itemStack, copyWith(itemData, currentValues, null, null));
    }

    /**
     * 删除物品的当前覆盖值并返回新物品。
     *
     * @param itemStack 物品
     * @param key 节点键
     * @return 新物品
     */
    public static ItemStack withoutCurrentValue(ItemStack itemStack, String key) {
        ItemData itemData = getItemData(itemStack);
        if (itemData == null || key == null) {
            return itemStack == null ? ItemStack.AIR : itemStack;
        }
        Map<String, String> currentValues = new LinkedHashMap<>(itemData.getCurrentValues());
        currentValues.remove(key);
        return withItemData(itemStack, copyWith(itemData, currentValues, null, null));
    }

    private static ItemData copyWith(ItemData itemData, Map<String, String> currentValues,
                                     Map<String, Object> skillMetaCurrent, Map<String, Object> nbtCurrent) {
        return new ItemData(itemData.getItemId(), itemData.getDefinitionHash(), itemData.getUpdatePolicy(),
                itemData.getDefaultValues(),
                currentValues == null ? itemData.getCurrentValues() : currentValues,
                itemData.getSkillMetaDefaultValues(),
                skillMetaCurrent == null ? itemData.getSkillMetaCurrentValues() : skillMetaCurrent,
                itemData.getNbtDefaultValues(),
                nbtCurrent == null ? itemData.getNbtCurrentValues() : nbtCurrent,
                itemData.getAttributeDefaultValues(), itemData.getEnchantmentDefaultValues(), itemData.getCreatedAt());
    }

    private static NodeResolutionContext createNodeContext(ItemBuildContext buildContext) {
        ItemData itemData = buildContext.getItemData();
        boolean resetNodes = buildContext.getParseMode() == NodeResolutionContext.ParseMode.REROLL
                || buildContext.getRefreshMode() == ItemUpdatePolicy.REBUILD;
        boolean resetCurrentValues = resetNodes
                || buildContext.getRefreshMode() == ItemUpdatePolicy.RESET_EXTERNAL;
        return new NodeResolutionContext(buildContext.getVariables(),
                itemData == null || resetNodes ? Map.of() : itemData.getDefaultValues(),
                itemData == null || resetCurrentValues ? Map.of() : itemData.getCurrentValues(),
                buildContext.getRandom(),
                buildContext.getPlayer(), itemData, buildContext.getParseMode(), buildContext.getRefreshMode());
    }

    private static ItemStack rebuild(ItemStack itemStack, ItemData itemData, NodeResolutionContext.ParseMode parseMode,
                                     ItemUpdatePolicy refreshMode, RPGPlayer rpgPlayer) {
        ItemDefinition definition = resolveDefinition(itemData.getItemId());
        if (definition == null) {
            MSLogger.warn("物品库未找到物品 {},无法更新物品", itemData.getItemId());
            return itemStack;
        }
        ItemBuildContext context = new ItemBuildContext(definition.getId(), itemStack.amount(), rpgPlayer, Map.of(), null,
                itemData, parseMode, refreshMode);
        NodeResolutionContext nodeContext = createNodeContext(context);
        resolveNamedNodes(definition, nodeContext);
        return ITEM_RENDERER.render(definition, context, nodeContext, NODE_ENGINE, itemStack);
    }

    private static void resolveNamedNodes(ItemDefinition definition, NodeResolutionContext context) {
        for (Map.Entry<String, NodeDefinition> entry : definition.getSections().entrySet()) {
            if (!"data".equalsIgnoreCase(entry.getValue().getType())) {
                NODE_ENGINE.resolveText("<" + entry.getKey() + ">", definition, context);
            }
        }
        for (Map.Entry<String, NodeDefinition> entry : context.getImportedGlobalSections(definition).entrySet()) {
            if (!"data".equalsIgnoreCase(entry.getValue().getType())) {
                NODE_ENGINE.resolveText("<" + entry.getKey() + ">", definition, context);
            }
        }
    }
}
