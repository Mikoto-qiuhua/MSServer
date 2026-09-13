package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.List;

public class SPackCustomPacket implements ServerPacket{

    @SerializedName(value="id")
    private final String id;
    @SerializedName(value="data")
    private final List<String> data;

    public SPackCustomPacket(String id, List<String> data) {
        this.id = id;
        this.data = data;
    }

}
