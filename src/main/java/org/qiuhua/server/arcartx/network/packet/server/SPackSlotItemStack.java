package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.itemlib.ItemSerializer;

public class SPackSlotItemStack implements ServerPacket{

    @SerializedName(value="id")
    private String id;

    @SerializedName(value="jsonItem")
    private String jsonItem;

    @SerializedName(value="isStartWith")
    private boolean isStartWith;

    @SerializedName(value="isDelete")
    private boolean delete;

    public SPackSlotItemStack(String id, ItemStack itemStack) {
        this.id = id;
        this.jsonItem = ItemSerializer.serialize(itemStack);
    }

    public SPackSlotItemStack(String id, boolean isStartWith, boolean delete) {
        this.id = id;
        this.isStartWith = isStartWith;
        this.delete = delete;
    }


}
