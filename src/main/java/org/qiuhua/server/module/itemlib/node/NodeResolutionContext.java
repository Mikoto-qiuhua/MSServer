package org.qiuhua.server.module.itemlib.node;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.random.RandomGenerator;

import lombok.Getter;
import org.qiuhua.server.module.itemlib.ItemDefinition;
import org.qiuhua.server.module.itemlib.ItemManager;
import org.qiuhua.server.module.itemlib.ItemData;
import org.qiuhua.server.module.itemlib.ItemUpdatePolicy;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 单次节点解析上下文。
 */
public class NodeResolutionContext {

    /**
     * 单次解析使用的导入快照，避免逐个节点重复展开或在递归中使用不同的覆盖结果。
     */
    private final Map<ItemDefinition, Map<String, NodeDefinition>> importedGlobalSections = new IdentityHashMap<>();

    /**
     * 获取当前物品在本次解析中的全局节点导入快照。
     *
     * @param definition 物品定义
     * @return 按配置顺序合并后的只读节点映射
     */
    public Map<String, NodeDefinition> getImportedGlobalSections(ItemDefinition definition) {
        return importedGlobalSections.computeIfAbsent(definition, ItemManager::resolveImportedGlobalSections);
    }

    /**
     * 节点解析模式。
     */
    public enum ParseMode {
        CREATE,
        REFRESH,
        REROLL,
        PACK
    }

    /**
     * 临时变量。
     */
    @Getter
    private final Map<String, String> variables;

    /**
     * 默认节点值。
     */
    @Getter
    private final Map<String, String> defaultValues;

    /**
     * 当前覆盖值。
     */
    @Getter
    private final Map<String, String> currentValues;

    /**
     * 本次渲染的只读节点值。
     */
    @Getter
    private final Map<String, String> runtimeValues;

    /**
     * 当前节点调用链。
     */
    @Getter
    private final Deque<String> resolvingStack;

    /**
     * 本次解析随机源。
     */
    @Getter
    private final RandomGenerator random;

    /**
     * 可选角色玩家。
     */
    @Getter
    private final RPGPlayer player;

    /**
     * 当前物品实例数据。
     */
    @Getter
    private final ItemData itemData;

    /**
     * 当前解析模式。
     */
    @Getter
    private final ParseMode parseMode;

    /**
     * 当前刷新模式（仅 REFRESH 解析时有意义）。
     */
    @Getter
    private final ItemUpdatePolicy refreshMode;

    /**
     * 本次渲染产生的双份存储结果（组件默认值/覆盖值）。
     */
    @Getter
    private final RefreshResult refreshResult;

    /**
     * 刷新双份存储结果容器。
     */
    public static class RefreshResult {

        private Map<String, Object> skillMetaDefaultValues = new LinkedHashMap<>();
        private Map<String, Object> skillMetaCurrentValues = new LinkedHashMap<>();
        private Map<String, Object> nbtDefaultValues = new LinkedHashMap<>();
        private Map<String, Object> nbtCurrentValues = new LinkedHashMap<>();
        private Map<String, Object> attributeDefaultValues = new LinkedHashMap<>();
        private Map<String, Object> enchantmentDefaultValues = new LinkedHashMap<>();

        /**
         * 获取技能 meta 默认值。
         *
         * @return 技能 meta 默认值
         */
        public Map<String, Object> getSkillMetaDefaultValues() {
            return skillMetaDefaultValues;
        }

        /**
         * 设置技能 meta 默认值。
         *
         * @param skillMetaDefaultValues 技能 meta 默认值
         */
        public void setSkillMetaDefaultValues(Map<String, Object> skillMetaDefaultValues) {
            this.skillMetaDefaultValues = skillMetaDefaultValues == null ? Map.of() : skillMetaDefaultValues;
        }

        /**
         * 获取技能 meta 覆盖值。
         *
         * @return 技能 meta 覆盖值
         */
        public Map<String, Object> getSkillMetaCurrentValues() {
            return skillMetaCurrentValues;
        }

        /**
         * 设置技能 meta 覆盖值。
         *
         * @param skillMetaCurrentValues 技能 meta 覆盖值
         */
        public void setSkillMetaCurrentValues(Map<String, Object> skillMetaCurrentValues) {
            this.skillMetaCurrentValues = skillMetaCurrentValues == null ? Map.of() : skillMetaCurrentValues;
        }

        /**
         * 获取自定义 NBT 默认值。
         *
         * @return 自定义 NBT 默认值
         */
        public Map<String, Object> getNbtDefaultValues() {
            return nbtDefaultValues;
        }

        /**
         * 设置自定义 NBT 默认值。
         *
         * @param nbtDefaultValues 自定义 NBT 默认值
         */
        public void setNbtDefaultValues(Map<String, Object> nbtDefaultValues) {
            this.nbtDefaultValues = nbtDefaultValues == null ? Map.of() : nbtDefaultValues;
        }

        /**
         * 获取自定义 NBT 覆盖值。
         *
         * @return 自定义 NBT 覆盖值
         */
        public Map<String, Object> getNbtCurrentValues() {
            return nbtCurrentValues;
        }

        /**
         * 设置自定义 NBT 覆盖值。
         *
         * @param nbtCurrentValues 自定义 NBT 覆盖值
         */
        public void setNbtCurrentValues(Map<String, Object> nbtCurrentValues) {
            this.nbtCurrentValues = nbtCurrentValues == null ? Map.of() : nbtCurrentValues;
        }

        /**
         * 获取属性默认值。
         *
         * @return 属性默认值
         */
        public Map<String, Object> getAttributeDefaultValues() {
            return attributeDefaultValues;
        }

        /**
         * 设置属性默认值。
         *
         * @param attributeDefaultValues 属性默认值
         */
        public void setAttributeDefaultValues(Map<String, Object> attributeDefaultValues) {
            this.attributeDefaultValues = attributeDefaultValues == null ? Map.of() : attributeDefaultValues;
        }

        /**
         * 获取附魔默认值。
         *
         * @return 附魔默认值
         */
        public Map<String, Object> getEnchantmentDefaultValues() {
            return enchantmentDefaultValues;
        }

        /**
         * 设置附魔默认值。
         *
         * @param enchantmentDefaultValues 附魔默认值
         */
        public void setEnchantmentDefaultValues(Map<String, Object> enchantmentDefaultValues) {
            this.enchantmentDefaultValues = enchantmentDefaultValues == null ? Map.of() : enchantmentDefaultValues;
        }
    }

    /**
     * 创建节点解析上下文。
     *
     * @param variables 临时变量
     * @param defaultValues 默认节点值
     * @param currentValues 当前覆盖值
     * @param random 本次解析随机源
     * @param player 角色玩家
     * @param itemData 当前物品实例数据
     * @param parseMode 当前解析模式
     * @param refreshMode 当前刷新模式
     */
    public NodeResolutionContext(Map<String, String> variables, Map<String, String> defaultValues,
                                 Map<String, String> currentValues, RandomGenerator random, RPGPlayer player,
                                 ItemData itemData, ParseMode parseMode, ItemUpdatePolicy refreshMode) {
        this.variables = new LinkedHashMap<>(variables == null ? Map.of() : variables);
        this.defaultValues = new LinkedHashMap<>(defaultValues == null ? Map.of() : defaultValues);
        this.currentValues = new LinkedHashMap<>(currentValues == null ? Map.of() : currentValues);
        this.runtimeValues = new LinkedHashMap<>();
        this.resolvingStack = new ArrayDeque<>();
        this.random = random == null ? RandomGenerator.getDefault() : random;
        this.player = player;
        this.itemData = itemData;
        this.parseMode = parseMode == null ? ParseMode.CREATE : parseMode;
        this.refreshMode = refreshMode == null ? ItemUpdatePolicy.PRESERVE_DATA : refreshMode;
        this.refreshResult = new RefreshResult();
    }

    /**
     * 创建节点解析上下文（不指定刷新模式，默认保留数据）。
     *
     * @param variables 临时变量
     * @param defaultValues 默认节点值
     * @param currentValues 当前覆盖值
     * @param random 本次解析随机源
     * @param player 角色玩家
     * @param itemData 当前物品实例数据
     * @param parseMode 当前解析模式
     */
    public NodeResolutionContext(Map<String, String> variables, Map<String, String> defaultValues,
                                 Map<String, String> currentValues, RandomGenerator random, RPGPlayer player,
                                 ItemData itemData, ParseMode parseMode) {
        this(variables, defaultValues, currentValues, random, player, itemData, parseMode,
                ItemUpdatePolicy.PRESERVE_DATA);
    }
}
