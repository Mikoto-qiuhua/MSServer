package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackRemoveWorldTexture implements ServerPacket {
    @SerializedName(value="id")
    private final String id;

    public SPackRemoveWorldTexture(String id) {
        this.id = id;
    }

}
