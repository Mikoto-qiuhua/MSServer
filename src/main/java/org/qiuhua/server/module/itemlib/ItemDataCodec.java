package org.qiuhua.server.module.itemlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;
import org.qiuhua.server.utils.TagMapToNbtConverter;

/**
 * 负责物品实例数据与 Minestom NBT 标签之间的转换。
 */
public class ItemDataCodec {

    private static final Tag<BinaryTag> ITEM_DATA = Tag.NBT("item_data");
    private static final String ITEM_ID = "item_id";
    private static final String DEFINITION_HASH = "definition_hash";
    private static final String UPDATE_POLICY = "update_policy";
    private static final String DEFAULT_VALUES = "default_values";
    private static final String CURRENT_VALUES = "current_values";
    private static final String SKILL_META_DEFAULT_VALUES = "skill_meta_default_values";
    private static final String SKILL_META_CURRENT_VALUES = "skill_meta_current_values";
    private static final String NBT_DEFAULT_VALUES = "nbt_default_values";
    private static final String NBT_CURRENT_VALUES = "nbt_current_values";
    private static final String ATTRIBUTE_DEFAULT_VALUES = "attribute_default_values";
    private static final String CREATED_AT = "created_at";

    /**
     * 将物品实例数据编码为 NBT。
     *
     * @param itemData 物品实例数据
     * @return 编码结果
     */
    public static CompoundBinaryTag encode(ItemData itemData) {
        if (itemData == null) {
            return CompoundBinaryTag.empty();
        }
        CompoundBinaryTag.Builder builder = CompoundBinaryTag.builder()
                .putString(ITEM_ID, valueOrEmpty(itemData.getItemId()))
                .putString(DEFINITION_HASH, valueOrEmpty(itemData.getDefinitionHash()))
                .putString(UPDATE_POLICY, valueOrEmpty(itemData.getUpdatePolicy()))
                .put(DEFAULT_VALUES, encodeMap(itemData.getDefaultValues()))
                .put(CURRENT_VALUES, encodeMap(itemData.getCurrentValues()))
                .put(SKILL_META_DEFAULT_VALUES, encodeStructuredMap(itemData.getSkillMetaDefaultValues()))
                .put(SKILL_META_CURRENT_VALUES, encodeStructuredMap(itemData.getSkillMetaCurrentValues()))
                .put(NBT_DEFAULT_VALUES, encodeStructuredMap(itemData.getNbtDefaultValues()))
                .put(NBT_CURRENT_VALUES, encodeStructuredMap(itemData.getNbtCurrentValues()))
                .put(ATTRIBUTE_DEFAULT_VALUES, encodeAttributeDefaults(itemData.getAttributeDefaultValues()));
        if (itemData.getCreatedAt() != null) {
            builder.putString(CREATED_AT, itemData.getCreatedAt().toString());
        }
        return builder.build();
    }

    /**
     * 从 NBT 解码物品实例数据。
     *
     * @param tag NBT 数据
     * @return 解码结果，输入无效时返回 null
     */
    public static ItemData decode(CompoundBinaryTag tag) {
        if (tag == null) {
            return null;
        }
        try {
            return new ItemData(
                    nullableValue(tag.getString(ITEM_ID, "")),
                    nullableValue(tag.getString(DEFINITION_HASH, "")),
                    tag.getString(UPDATE_POLICY, "PRESERVE_DATA"),
                    decodeMap(tag.getCompound(DEFAULT_VALUES, CompoundBinaryTag.empty())),
                    decodeMap(tag.getCompound(CURRENT_VALUES, CompoundBinaryTag.empty())),
                    decodeStructuredMap(tag.getCompound(SKILL_META_DEFAULT_VALUES, CompoundBinaryTag.empty())),
                    decodeStructuredMap(tag.getCompound(SKILL_META_CURRENT_VALUES, CompoundBinaryTag.empty())),
                    decodeStructuredMap(tag.getCompound(NBT_DEFAULT_VALUES, CompoundBinaryTag.empty())),
                    decodeStructuredMap(tag.getCompound(NBT_CURRENT_VALUES, CompoundBinaryTag.empty())),
                    decodeAttributeDefaults(tag.get(ATTRIBUTE_DEFAULT_VALUES)),
                    decodeCreatedAt(tag));
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /**
     * 读取物品上的实例数据。
     *
     * @param itemStack 物品
     * @return 实例数据
     */
    public static ItemData read(ItemStack itemStack) {
        if (itemStack == null) {
            return null;
        }
        BinaryTag tag = itemStack.getTag(ITEM_DATA);
        return tag instanceof CompoundBinaryTag compoundTag ? decode(compoundTag) : null;
    }

    /**
     * 将实例数据写入物品并返回新物品。
     *
     * @param itemStack 物品
     * @param itemData 实例数据
     * @return 新物品
     */
    public static ItemStack write(ItemStack itemStack, ItemData itemData) {
        if (itemStack == null) {
            return ItemStack.AIR;
        }
        return itemStack.withTag(ITEM_DATA, encode(itemData));
    }

    /**
     * 将实例数据写入物品构建器。
     *
     * @param builder 物品构建器
     * @param itemData 实例数据
     */
    public static void write(ItemStack.Builder builder, ItemData itemData) {
        if (builder != null) {
            builder.setTag(ITEM_DATA, encode(itemData));
        }
    }

    private static CompoundBinaryTag encodeMap(Map<String, String> values) {
        CompoundBinaryTag.Builder builder = CompoundBinaryTag.builder();
        if (values != null) {
            values.forEach((key, value) -> {
                if (key != null && value != null) {
                    builder.putString(key, value);
                }
            });
        }
        return builder.build();
    }

    private static Map<String, String> decodeMap(CompoundBinaryTag tag) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String key : tag.keySet()) {
            String value = tag.getString(key, null);
            if (value != null) {
                values.put(key, value);
            }
        }
        return values;
    }

    private static CompoundBinaryTag encodeStructuredMap(Map<String, Object> values) {
        return TagMapToNbtConverter.convertTagMapToNbt(values == null ? Map.of() : values);
    }

    /**
     * 将属性默认值映射编码为按顺序存储的列表标签。
     *
     * <p>每个列表元素为 {@code {uuid, attribute_key, ...}} 复合标签，保证刷新时默认值的键序稳定。</p>
     *
     * @param values UUID 到属性字段映射的顺序表
     * @return 属性默认值列表标签
     */
    private static ListBinaryTag encodeAttributeDefaults(Map<String, Object> values) {
        List<BinaryTag> tags = new ArrayList<>();
        if (values != null) {
            values.forEach((uuid, value) -> {
                Map<String, Object> element = new LinkedHashMap<>();
                element.put("uuid", uuid);
                if (value instanceof Map<?, ?> map) {
                    map.forEach((key, nestedValue) -> element.put(String.valueOf(key), nestedValue));
                }
                tags.add(TagMapToNbtConverter.convertTagMapToNbt(element));
            });
        }
        return ListBinaryTag.listBinaryTag(BinaryTagTypes.COMPOUND, tags);
    }

    private static Map<String, Object> decodeStructuredMap(CompoundBinaryTag tag) {
        return TagMapToNbtConverter.convertNbtToTagMap(tag);
    }

    /**
     * 从标签解码属性默认值映射（保持键序）。
     *
     * <p>新格式为列表标签 {@code [{uuid, ...}]}；旧格式为复合标签 {@code {uuid: {...}}}，兼容读取。</p>
     *
     * @param tag 属性默认值标签
     * @return 属性默认值映射
     */
    private static Map<String, Object> decodeAttributeDefaults(BinaryTag tag) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (tag instanceof ListBinaryTag listTag) {
            for (BinaryTag element : listTag) {
                if (element instanceof CompoundBinaryTag compoundTag) {
                    String uuid = compoundTag.getString("uuid", "");
                    if (uuid.isEmpty()) {
                        continue;
                    }
                    Map<String, Object> fields = TagMapToNbtConverter.convertNbtToTagMap(compoundTag);
                    fields.remove("uuid");
                    result.put(uuid, fields);
                }
            }
        } else if (tag instanceof CompoundBinaryTag compoundTag) {
            result.putAll(TagMapToNbtConverter.convertNbtToTagMap(compoundTag));
        }
        return result;
    }

    private static Long decodeCreatedAt(CompoundBinaryTag tag) {
        String createdAt = tag.getString(CREATED_AT, null);
        if (createdAt == null) {
            return null;
        }
        try {
            return Long.parseLong(createdAt);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String nullableValue(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
