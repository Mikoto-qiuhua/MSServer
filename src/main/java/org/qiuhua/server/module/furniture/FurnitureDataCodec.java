package org.qiuhua.server.module.furniture;

import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minestom.server.item.ItemStack;
import net.minestom.server.tag.Tag;

/**
 * 家具物品组件数据编解码器。
 */
public class FurnitureDataCodec {

    /** 家具组件 NBT 标签。 */
    private static final Tag<BinaryTag> FURNITURE_DATA = Tag.NBT("furniture_data");

    /** 数据结构版本字段名。 */
    private static final String SCHEMA_VERSION = "schema_version";

    /** 家具标识字段名。 */
    private static final String FURNITURE_ID = "furniture_id";

    private FurnitureDataCodec() {
    }

    /**
     * 编码家具物品组件数据。
     *
     * @param furnitureData 家具物品组件数据
     * @return NBT 数据
     */
    public static CompoundBinaryTag encode(FurnitureData furnitureData) {
        if (furnitureData == null || furnitureData.getFurnitureId() == null || furnitureData.getFurnitureId().isEmpty()) {
            return CompoundBinaryTag.empty();
        }
        return CompoundBinaryTag.builder()
                .putInt(SCHEMA_VERSION, furnitureData.getSchemaVersion())
                .putString(FURNITURE_ID, furnitureData.getFurnitureId())
                .build();
    }

    /**
     * 解码家具物品组件数据。
     *
     * @param tag NBT 数据
     * @return 家具物品组件数据，无效时返回 null
     */
    public static FurnitureData decode(CompoundBinaryTag tag) {
        if (tag == null) {
            return null;
        }
        String furnitureId = tag.getString(FURNITURE_ID, "");
        if (furnitureId.isEmpty()) {
            return null;
        }
        return new FurnitureData(tag.getInt(SCHEMA_VERSION, 1), furnitureId);
    }

    /**
     * 读取物品的家具组件数据。
     *
     * @param itemStack 物品
     * @return 家具物品组件数据，不存在时返回 null
     */
    public static FurnitureData read(ItemStack itemStack) {
        if (itemStack == null) {
            return null;
        }
        BinaryTag tag = itemStack.getTag(FURNITURE_DATA);
        return tag instanceof CompoundBinaryTag compoundTag ? decode(compoundTag) : null;
    }

    /**
     * 将家具组件数据写入物品。
     *
     * @param itemStack 物品
     * @param furnitureData 家具物品组件数据
     * @return 写入后的物品
     */
    public static ItemStack write(ItemStack itemStack, FurnitureData furnitureData) {
        if (itemStack == null) {
            return ItemStack.AIR;
        }
        return furnitureData == null ? itemStack.withTag(FURNITURE_DATA, null)
                : itemStack.withTag(FURNITURE_DATA, encode(furnitureData));
    }

    /**
     * 将家具组件数据写入物品构建器。
     *
     * @param builder 物品构建器
     * @param furnitureData 家具物品组件数据
     */
    public static void write(ItemStack.Builder builder, FurnitureData furnitureData) {
        if (builder != null) {
            builder.setTag(FURNITURE_DATA, furnitureData == null ? null : encode(furnitureData));
        }
    }
}
