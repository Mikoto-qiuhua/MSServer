package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackDamageDisplay implements ServerPacket {
    @SerializedName(value="configId")
    private final String configId;

    @SerializedName(value="count")
    private final double count;

    @SerializedName(value="x")
    private final double x;

    @SerializedName(value="y")
    private final double y;

    @SerializedName(value="z")
    private final double z;

    public SPackDamageDisplay(String configId, double count, double x, double y, double z) {
        this.configId = configId;
        this.count = count;
        this.x = x;
        this.y = y;
        this.z = z;
    }
}
