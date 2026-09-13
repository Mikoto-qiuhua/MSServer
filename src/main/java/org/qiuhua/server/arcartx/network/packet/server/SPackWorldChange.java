package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackWorldChange implements ServerPacket {

    @SerializedName(value="worldName")
    private final String worldName;

    public SPackWorldChange(String worldName) {
        this.worldName = worldName;
    }
}
