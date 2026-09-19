package org.qiuhua.server.module.relic;

import java.util.ArrayList;
import java.util.List;

import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.kyori.adventure.nbt.StringBinaryTag;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;

/**
 * 遗物物品组件数据编解码器。
 * <p>NBT 键 {@code relic_data}，保存一个效果条目列表；空列表即空组件。</p>
 */
public class RelicDataCodec {

    /** 遗物组件 NBT 标签。 */
    private static final Tag<BinaryTag> RELIC_DATA = Tag.NBT("relic_data");

    /** 数据结构版本字段名。 */
    private static final String SCHEMA_VERSION = "schema_version";

    /** 效果条目列表字段名。 */
    private static final String ENTRIES = "entries";

    /** 单条效果的 id 字段名。 */
    private static final String ID = "id";

    /** 单条效果的描述字段名。 */
    private static final String DESCRIPTION = "description";

    private RelicDataCodec() {
    }

    /**
     * 编码遗物物品组件数据。
     *
     * @param data 遗物物品组件数据
     * @return NBT 数据
     */
    public static CompoundBinaryTag encode(RelicEffectData data) {
        if (data == null) {
            return CompoundBinaryTag.empty();
        }
        List<BinaryTag> tags = data.getEntries().stream()
                .map(RelicDataCodec::encodeEntry)
                .map(tag -> (BinaryTag) tag)
                .toList();
        ListBinaryTag entries = tags.isEmpty()
                ? ListBinaryTag.empty()
                : ListBinaryTag.listBinaryTag(BinaryTagTypes.COMPOUND, tags);
        return CompoundBinaryTag.builder()
                .putInt(SCHEMA_VERSION, data.getSchemaVersion())
                .put(ENTRIES, entries)
                .build();
    }

    /**
     * 解码遗物物品组件数据。
     *
     * @param tag NBT 数据
     * @return 遗物物品组件数据，无效时返回 null
     */
    public static RelicEffectData decode(CompoundBinaryTag tag) {
        if (tag == null) {
            return null;
        }
        RelicEffectData data = new RelicEffectData(tag.getInt(SCHEMA_VERSION, 1), decodeEntries(tag.get(ENTRIES)));
        return data.getEntries().isEmpty() && !tag.containsKey(ENTRIES) ? null : data;
    }

    /**
     * 读取物品的遗物组件数据。
     *
     * @param itemStack 物品
     * @return 遗物物品组件数据，不存在时返回 null
     */
    public static RelicEffectData read(ItemStack itemStack) {
        if (itemStack == null) {
            return null;
        }
        BinaryTag tag = itemStack.getTag(RELIC_DATA);
        return tag instanceof CompoundBinaryTag compoundTag ? decode(compoundTag) : null;
    }

    /**
     * 将遗物组件数据写入物品。
     *
     * @param itemStack 物品
     * @param data 遗物物品组件数据
     * @return 写入后的物品
     */
    public static ItemStack write(ItemStack itemStack, RelicEffectData data) {
        if (itemStack == null) {
            return ItemStack.AIR;
        }
        return itemStack.withTag(RELIC_DATA, encode(data));
    }

    /**
     * 将遗物组件数据写入物品构建器。
     *
     * @param builder 物品构建器
     * @param data 遗物物品组件数据
     */
    public static void write(ItemStack.Builder builder, RelicEffectData data) {
        if (builder != null) {
            builder.setTag(RELIC_DATA, encode(data));
        }
    }

    private static CompoundBinaryTag encodeEntry(RelicEffectEntry entry) {
        List<BinaryTag> tags = entry.getDescription().stream()
                .map(StringBinaryTag::stringBinaryTag)
                .map(tag -> (BinaryTag) tag)
                .toList();
        ListBinaryTag description = tags.isEmpty()
                ? ListBinaryTag.empty()
                : ListBinaryTag.listBinaryTag(BinaryTagTypes.STRING, tags);
        return CompoundBinaryTag.builder()
                .putString(ID, entry.getId())
                .put(DESCRIPTION, description)
                .build();
    }

    private static List<RelicEffectEntry> decodeEntries(BinaryTag tag) {
        if (!(tag instanceof ListBinaryTag list)) {
            return List.of();
        }
        List<RelicEffectEntry> result = new ArrayList<>();
        for (BinaryTag value : list) {
            if (value instanceof CompoundBinaryTag entry) {
                String id = entry.getString(ID, "");
                if (!id.isEmpty()) {
                    result.add(new RelicEffectEntry(id, decodeDescription(entry.get(DESCRIPTION))));
                }
            }
        }
        return List.copyOf(result);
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
}