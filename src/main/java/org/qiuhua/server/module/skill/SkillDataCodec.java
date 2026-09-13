package org.qiuhua.server.module.skill;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.ByteBinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.DoubleBinaryTag;
import net.kyori.adventure.nbt.FloatBinaryTag;
import net.kyori.adventure.nbt.IntBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.kyori.adventure.nbt.LongBinaryTag;
import net.kyori.adventure.nbt.StringBinaryTag;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;

/**
 * 技能物品组件数据编解码器。
 */
public class SkillDataCodec {

    /** 技能组件 NBT 标签。 */
    private static final Tag<BinaryTag> SKILL_DATA = Tag.NBT("skill_data");

    /** 数据结构版本字段名。 */
    private static final String SCHEMA_VERSION = "schema_version";

    /** 技能标识字段名。 */
    private static final String SKILL_ID = "skill_id";

    /** 技能元数据字段名。 */
    private static final String META = "meta";

    /** 技能描述字段名。 */
    private static final String DESCRIPTION = "description";

    private SkillDataCodec() {
    }

    /**
     * 编码技能物品组件数据。
     *
     * @param skillData 技能物品组件数据
     * @return NBT 数据
     */
    public static CompoundBinaryTag encode(SkillData skillData) {
        if (skillData == null || skillData.getSkillId() == null || skillData.getSkillId().isEmpty()) {
            return CompoundBinaryTag.empty();
        }
        return CompoundBinaryTag.builder()
                .putInt(SCHEMA_VERSION, skillData.getSchemaVersion())
                .putString(SKILL_ID, skillData.getSkillId())
                .put(META, encodeMeta(skillData.getMeta()))
                .put(DESCRIPTION, encodeDescription(skillData.getDescription()))
                .build();
    }

    /**
     * 解码技能物品组件数据。
     *
     * @param tag NBT 数据
     * @return 技能物品组件数据，无效时返回 null
     */
    public static SkillData decode(CompoundBinaryTag tag) {
        if (tag == null) {
            return null;
        }
        String skillId = tag.getString(SKILL_ID, "");
        if (skillId.isEmpty()) {
            return null;
        }
        return new SkillData(tag.getInt(SCHEMA_VERSION, 1), skillId,
                decodeMeta(tag.getCompound(META, CompoundBinaryTag.empty())),
                decodeDescription(tag.get(DESCRIPTION)));
    }

    /**
     * 读取物品的技能组件数据。
     *
     * @param itemStack 物品
     * @return 技能物品组件数据，不存在时返回 null
     */
    public static SkillData read(ItemStack itemStack) {
        if (itemStack == null) {
            return null;
        }
        BinaryTag tag = itemStack.getTag(SKILL_DATA);
        return tag instanceof CompoundBinaryTag compoundTag ? decode(compoundTag) : null;
    }

    /**
     * 将技能组件数据写入物品。
     *
     * @param itemStack 物品
     * @param skillData 技能物品组件数据
     * @return 写入后的物品
     */
    public static ItemStack write(ItemStack itemStack, SkillData skillData) {
        if (itemStack == null) {
            return ItemStack.AIR;
        }
        return skillData == null ? itemStack.withTag(SKILL_DATA, null) : itemStack.withTag(SKILL_DATA, encode(skillData));
    }

    /**
     * 将技能组件数据写入物品构建器。
     *
     * @param builder 物品构建器
     * @param skillData 技能物品组件数据
     */
    public static void write(ItemStack.Builder builder, SkillData skillData) {
        if (builder != null) {
            builder.setTag(SKILL_DATA, skillData == null ? null : encode(skillData));
        }
    }

    private static CompoundBinaryTag encodeMeta(Map<String, Object> meta) {
        CompoundBinaryTag.Builder builder = CompoundBinaryTag.builder();
        (meta == null ? Map.<String, Object>of() : meta)
                .forEach((key, value) -> writeValue(builder, key, value));
        return builder.build();
    }

    private static ListBinaryTag encodeDescription(List<String> description) {
        List<BinaryTag> tags = (description == null ? List.<String>of() : description).stream()
                .map(StringBinaryTag::stringBinaryTag)
                .map(tag -> (BinaryTag) tag)
                .toList();
        return tags.isEmpty() ? ListBinaryTag.empty() : ListBinaryTag.listBinaryTag(BinaryTagTypes.STRING, tags);
    }

    private static Map<String, Object> decodeMeta(CompoundBinaryTag tag) {
        if (tag == null) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, ? extends BinaryTag> entry : tag) {
            Object value = readValue(entry.getValue());
            if (value != null) {
                result.put(entry.getKey(), value);
            }
        }
        return result;
    }

    private static List<String> decodeDescription(BinaryTag tag) {
        if (!(tag instanceof ListBinaryTag list)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (BinaryTag value : list) {
            if (value instanceof StringBinaryTag stringTag) {
                result.add(stringTag.value());
            }
        }
        return result;
    }

    private static void writeValue(CompoundBinaryTag.Builder builder, String key, Object value) {
        BinaryTag tag = writeValue(value);
        if (key != null && !key.isEmpty() && tag != null) {
            builder.put(key, tag);
        }
    }

    private static BinaryTag writeValue(Object value) {
        if (value instanceof String string) {
            return StringBinaryTag.stringBinaryTag(string);
        }
        if (value instanceof Integer integer) {
            return IntBinaryTag.intBinaryTag(integer);
        }
        if (value instanceof Long longValue) {
            return LongBinaryTag.longBinaryTag(longValue);
        }
        if (value instanceof Double doubleValue) {
            return DoubleBinaryTag.doubleBinaryTag(doubleValue);
        }
        if (value instanceof Float floatValue) {
            return FloatBinaryTag.floatBinaryTag(floatValue);
        }
        if (value instanceof Boolean booleanValue) {
            return ByteBinaryTag.byteBinaryTag(booleanValue ? (byte) 1 : (byte) 0);
        }
        if (value instanceof Map<?, ?> map) {
            CompoundBinaryTag.Builder builder = CompoundBinaryTag.builder();
            map.forEach((key, nestedValue) -> writeValue(builder, String.valueOf(key), nestedValue));
            return builder.build();
        }
        if (value instanceof List<?> list) {
            List<BinaryTag> tags = list.stream().map(SkillDataCodec::writeValue).filter(tag -> tag != null).toList();
            return tags.isEmpty() ? ListBinaryTag.empty() : ListBinaryTag.listBinaryTag(tags.getFirst().type(), tags);
        }
        return value == null ? null : StringBinaryTag.stringBinaryTag(String.valueOf(value));
    }

    private static Object readValue(BinaryTag tag) {
        if (tag instanceof StringBinaryTag stringTag) {
            return stringTag.value();
        }
        if (tag instanceof IntBinaryTag intTag) {
            return intTag.value();
        }
        if (tag instanceof LongBinaryTag longTag) {
            return longTag.value();
        }
        if (tag instanceof DoubleBinaryTag doubleTag) {
            return doubleTag.value();
        }
        if (tag instanceof FloatBinaryTag floatTag) {
            return floatTag.value();
        }
        if (tag instanceof ByteBinaryTag byteTag) {
            return byteTag.value() != 0;
        }
        if (tag instanceof CompoundBinaryTag compoundTag) {
            return decodeMeta(compoundTag);
        }
        if (tag instanceof ListBinaryTag listTag) {
            List<Object> result = new ArrayList<>();
            for (BinaryTag value : listTag) {
                Object decoded = readValue(value);
                if (decoded != null) {
                    result.add(decoded);
                }
            }
            return result;
        }
        return null;
    }
}
