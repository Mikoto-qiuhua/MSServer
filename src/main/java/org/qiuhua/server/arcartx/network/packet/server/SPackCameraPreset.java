package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackCameraPreset implements ServerPacket{

    @SerializedName(value="name")
    private final String name;

    public SPackCameraPreset(String name) {
        this.name = name;
    }
}
