package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackRemoveVariable implements ServerPacket {
    @SerializedName(value="name")
    private final String name;

    @SerializedName(value="startWith")
    private final boolean startWith;

    public SPackRemoveVariable(String name, boolean startWith) {
        this.name = name;
        this.startWith = startWith;
    }



}
