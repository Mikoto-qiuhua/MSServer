package org.qiuhua.server.module.itemlib;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import lombok.Getter;

/**
 * 物品实例在物品库中的持久化数据。
 */
public class ItemData {

    /**
     * 物品 ID
     */
    @Getter
    private final String itemId;

    /**
     * 定义 hash
     */
    @Getter
    private final String definitionHash;

    /**
     * 刷新模式
     */
    @Getter
    private final String updatePolicy;

    /**
     * 节点默认值
     */
    @Getter
    private final Map<String, String> defaultValues;

    /**
     * 节点当前覆盖值
     */
    @Getter
    private final Map<String, String> currentValues;

    /**
     * 技能 meta 默认值（配置解析）
     */
    @Getter
    private final Map<String, Object> skillMetaDefaultValues;

    /**
     * 技能 meta 覆盖值（外部修改）
     */
    @Getter
    private final Map<String, Object> skillMetaCurrentValues;

    /**
     * 自定义 NBT 默认值（配置解析，结构化）
     */
    @Getter
    private final Map<String, Object> nbtDefaultValues;

    /**
     * 自定义 NBT 覆盖值（外部修改，结构化）
     */
    @Getter
    private final Map<String, Object> nbtCurrentValues;

    /**
     * 属性默认值（UUID -> {attribute_key, attribute_name, read_pattern, amount, enchantment_count}，按配置顺序）
     */
    @Getter
    private final Map<String, Object> attributeDefaultValues;

    /**
     * 附魔默认值（UUID -> {enchantment_id, level}，按配置顺序）。
     */
    @Getter
    private final Map<String, Object> enchantmentDefaultValues;

    /**
     * 创建时间戳
     */
    @Getter
    private final Long createdAt;

    /**
     * 创建物品实例数据。
     *
     * @param itemId 物品 ID
     * @param definitionHash 定义 hash
     * @param updatePolicy 刷新模式
     * @param defaultValues 节点默认值
     * @param currentValues 节点当前覆盖值
     * @param skillMetaDefaultValues 技能 meta 默认值
     * @param skillMetaCurrentValues 技能 meta 覆盖值
     * @param nbtDefaultValues 自定义 NBT 默认值
     * @param nbtCurrentValues 自定义 NBT 覆盖值
     * @param attributeDefaultValues 属性默认值
     * @param createdAt 创建时间戳
     */
    public ItemData(String itemId, String definitionHash, String updatePolicy,
                    Map<String, String> defaultValues, Map<String, String> currentValues,
                    Map<String, Object> skillMetaDefaultValues, Map<String, Object> skillMetaCurrentValues,
                    Map<String, Object> nbtDefaultValues, Map<String, Object> nbtCurrentValues,
                    Map<String, Object> attributeDefaultValues, Long createdAt) {
        this(itemId, definitionHash, updatePolicy, defaultValues, currentValues, skillMetaDefaultValues,
                skillMetaCurrentValues, nbtDefaultValues, nbtCurrentValues, attributeDefaultValues, Map.of(), createdAt);
    }

    /**
     * 创建物品实例数据。
     *
     * @param itemId 物品 ID
     * @param definitionHash 定义 hash
     * @param updatePolicy 刷新模式
     * @param defaultValues 节点默认值
     * @param currentValues 节点当前覆盖值
     * @param skillMetaDefaultValues 技能 meta 默认值
     * @param skillMetaCurrentValues 技能 meta 覆盖值
     * @param nbtDefaultValues 自定义 NBT 默认值
     * @param nbtCurrentValues 自定义 NBT 覆盖值
     * @param attributeDefaultValues 属性默认值
     * @param enchantmentDefaultValues 附魔默认值
     * @param createdAt 创建时间戳
     */
    public ItemData(String itemId, String definitionHash, String updatePolicy,
                    Map<String, String> defaultValues, Map<String, String> currentValues,
                    Map<String, Object> skillMetaDefaultValues, Map<String, Object> skillMetaCurrentValues,
                    Map<String, Object> nbtDefaultValues, Map<String, Object> nbtCurrentValues,
                    Map<String, Object> attributeDefaultValues, Map<String, Object> enchantmentDefaultValues,
                    Long createdAt) {
        this.itemId = itemId;
        this.definitionHash = definitionHash;
        this.updatePolicy = updatePolicy;
        this.defaultValues = immutableCopy(defaultValues);
        this.currentValues = immutableCopy(currentValues);
        this.skillMetaDefaultValues = immutableCopy(skillMetaDefaultValues);
        this.skillMetaCurrentValues = immutableCopy(skillMetaCurrentValues);
        this.nbtDefaultValues = immutableCopy(nbtDefaultValues);
        this.nbtCurrentValues = immutableCopy(nbtCurrentValues);
        this.attributeDefaultValues = immutableCopy(attributeDefaultValues);
        this.enchantmentDefaultValues = immutableCopy(enchantmentDefaultValues);
        this.createdAt = createdAt;
    }

    /**
     * 创建仅携带基础识别字段的物品实例数据（用于重建等场景）。
     *
     * @param itemId 物品 ID
     * @param definitionHash 定义 hash
     * @param updatePolicy 刷新模式
     * @param defaultValues 节点默认值
     * @param currentValues 节点当前覆盖值
     * @param createdAt 创建时间戳
     */
    public ItemData(String itemId, String definitionHash, String updatePolicy,
                    Map<String, String> defaultValues, Map<String, String> currentValues, Long createdAt) {
        this(itemId, definitionHash, updatePolicy, defaultValues, currentValues,
                Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), createdAt);
    }

    private static <T> Map<String, T> immutableCopy(Map<String, T> values) {
        if (values == null || values.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
