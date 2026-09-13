package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackCamera implements ServerPacket{

    @SerializedName(value="x")
    private final double x;

    @SerializedName(value="y")
    private final double y;

    @SerializedName(value="z")
    private final double z;

    @SerializedName(value="freeView")
    private final boolean freeView;

    public SPackCamera(double x, double y, double z, boolean freeView) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.freeView = freeView;
    }


}
