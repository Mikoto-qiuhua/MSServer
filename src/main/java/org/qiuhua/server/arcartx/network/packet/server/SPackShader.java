package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackShader implements ServerPacket {
    @SerializedName(value="name")
    private final String name;

    @SerializedName(value="start")
    private final boolean start;

    public SPackShader(String name, boolean start) {
        this.name = name;
        this.start = start;
    }
}
