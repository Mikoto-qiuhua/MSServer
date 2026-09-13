package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackBlockModel implements ServerPacket {
    @SerializedName(value="x")
    private final int x;

    @SerializedName(value="y")
    private final int y;

    @SerializedName(value="z")
    private final int z;

    @SerializedName(value="model")
    private final String model;

    public SPackBlockModel(int x, int y, int z, String model) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.model = model;
    }
}
