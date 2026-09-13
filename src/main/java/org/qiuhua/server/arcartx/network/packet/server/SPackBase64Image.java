package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackBase64Image implements ServerPacket {

    @SerializedName(value="name")
    @Getter
    private final String name;

    @SerializedName(value="image")
    @Getter
    private final String base64;

    public SPackBase64Image(String name, String base64) {
        this.name = name;
        this.base64 = base64;
    }

}
