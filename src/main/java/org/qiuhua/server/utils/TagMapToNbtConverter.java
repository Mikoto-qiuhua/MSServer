package org.qiuhua.server.utils;

import net.kyori.adventure.nbt.*;
import net.minestom.server.component.DataComponent;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.component.CustomData;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TagMapToNbtConverter {

    /**
     * 将 tagMap 替换进 ItemStack.Builder
     * @param builder
     * @param tagMap
     */
    public static void convertTagMapToItem(ItemStack.Builder builder, Map<String, Object> tagMap) {
        builder.set(DataComponents.CUSTOM_DATA, new CustomData(convertTagMapToNbt(tagMap)));
    }

    /**
     * 将tagMap写入到物品
     * @param itemStack
     * @param tagMap
     * @return
     */
    public static ItemStack convertTagMapToItem(ItemStack itemStack, Map<String, Object> tagMap) {
        return itemStack.withTag(Tag.NBT(""), convertTagMapToNbt(tagMap));
    }


    /**
     * 使用点号路径查找节点值
     * 例如: "equip.type" 会查找 map.get("equip").get("type")
     *
     * @param map 源Map
     * @param path 路径，使用点号分隔，如 "enchantment.slot1.type"
     * @return 找到的值，未找到返回 null
     */
    @SuppressWarnings("unchecked")
    public static Object getByPath(Map<String, Object> map, String path) {
        if (map == null || path == null || path.isEmpty()) {
            return null;
        }
        String[] keys = path.split("\\.");
        Map<String, Object> current = map;
        for (int i = 0; i < keys.length - 1; i++) {
            Object obj = current.get(keys[i]);
            if (!(obj instanceof Map)) {
                return null; // 路径中断
            }
            current = (Map<String, Object>) obj;
        }
        return current.get(keys[keys.length - 1]);
    }


    /**
     * 递归将 Map 转换为 CompoundBinaryTag
     *
     * @param tagMap 源 Map
     * @return 转换后的 NBT 复合标签
     */
    @SuppressWarnings("unchecked")
    public static CompoundBinaryTag convertTagMapToNbt(Map<String, Object> tagMap) {
        CompoundBinaryTag.Builder builder = CompoundBinaryTag.builder();
        for (Map.Entry<String, Object> entry : tagMap.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (value == null) {
                // 跳过 null 值
                continue;
            } else if (value instanceof String) {
                builder.putString(key, (String) value);
            } else if (value instanceof Integer) {
                builder.putInt(key, (Integer) value);
            } else if (value instanceof Long) {
                builder.putLong(key, (Long) value);
            } else if (value instanceof Double) {
                builder.putDouble(key, (Double) value);
            } else if (value instanceof Float) {
                builder.putFloat(key, (Float) value);
            } else if (value instanceof Boolean) {
                builder.putByte(key, ((Boolean) value) ? (byte) 1 : (byte) 0);
            } else if (value instanceof Map) {
                //递归处理嵌套 Map
                builder.put(key, convertTagMapToNbt((Map<String, Object>) value));
            } else if (value instanceof List) {
                builder.put(key, convertListToNbt((List<?>) value));
            } else {
                //其他类型转为字符串
                builder.putString(key, value.toString());
            }
        }

        return builder.build();
    }

    /**
     * 将 List 转换为 ListBinaryTag
     */
    @SuppressWarnings("unchecked")
    private static ListBinaryTag convertListToNbt(List<?> list) {
        if (list.isEmpty()) {
            return ListBinaryTag.empty();
        }

        // 检测列表元素类型
        Object first = list.getFirst();
        BinaryTagType<?> elementType;

        if (first instanceof String) {
            elementType = BinaryTagTypes.STRING;
            // 修复：显式转换为 BinaryTag
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) StringBinaryTag.stringBinaryTag(v.toString()))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        } else if (first instanceof Integer) {
            elementType = BinaryTagTypes.INT;
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) IntBinaryTag.intBinaryTag(((Number) v).intValue()))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        } else if (first instanceof Long) {
            elementType = BinaryTagTypes.LONG;
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) LongBinaryTag.longBinaryTag(((Number) v).longValue()))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        } else if (first instanceof Double) {
            elementType = BinaryTagTypes.DOUBLE;
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) DoubleBinaryTag.doubleBinaryTag(((Number) v).doubleValue()))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        } else if (first instanceof Float) {
            elementType = BinaryTagTypes.FLOAT;
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) FloatBinaryTag.floatBinaryTag(((Number) v).floatValue()))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        } else if (first instanceof Boolean) {
            elementType = BinaryTagTypes.BYTE;
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) ByteBinaryTag.byteBinaryTag(((Boolean) v) ? (byte) 1 : (byte) 0))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        } else if (first instanceof Map) {
            // 处理复合标签列表
            elementType = BinaryTagTypes.COMPOUND;
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) convertTagMapToNbt((Map<String, Object>) v))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        } else {
            // 默认转为字符串
            elementType = BinaryTagTypes.STRING;
            List<BinaryTag> binaryTags = list.stream()
                    .map(v -> (BinaryTag) StringBinaryTag.stringBinaryTag(v.toString()))
                    .toList();
            return ListBinaryTag.listBinaryTag(elementType, binaryTags);
        }
    }

    /**
     * 从 ItemStack 读取 TagMap 配置
     */
    public static Map<String, Object> getItemTagMap(ItemStack item) {
        CustomData customData = item.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return new HashMap<>();
        }
        return convertNbtToTagMap(customData.nbt());
    }

    /**
     * 递归将 NBT 转换回 Map（保持键序）。
     *
     * @param nbt 源 NBT 复合标签
     * @return 转换后的 Map
     */
    public static Map<String, Object> convertNbtToTagMap(CompoundBinaryTag nbt) {
        Map<String, Object> result = new LinkedHashMap<>();

        for (var entry : nbt) {
            String key = entry.getKey();
            BinaryTag value = entry.getValue();

            result.put(key, convertNbtValue(value));
        }

        return result;
    }

    /**
     * 将单个 NBT 值转换为 Java 对象
     */
    private static Object convertNbtValue(BinaryTag tag) {
        if (tag instanceof StringBinaryTag) {
            return ((StringBinaryTag) tag).value();
        } else if (tag instanceof IntBinaryTag) {
            return ((IntBinaryTag) tag).value();
        } else if (tag instanceof LongBinaryTag) {
            return ((LongBinaryTag) tag).value();
        } else if (tag instanceof DoubleBinaryTag) {
            return ((DoubleBinaryTag) tag).value();
        } else if (tag instanceof FloatBinaryTag) {
            return ((FloatBinaryTag) tag).value();
        } else if (tag instanceof ByteBinaryTag) {
            return ((ByteBinaryTag) tag).value() == 1;
        } else if (tag instanceof CompoundBinaryTag) {
            return convertNbtToTagMap((CompoundBinaryTag) tag);
        } else if (tag instanceof ListBinaryTag list) {
            List<Object> result = new ArrayList<>();
            for (BinaryTag element : list) {
                result.add(convertNbtValue(element));
            }
            return result;
        }
        return null;
    }




}
