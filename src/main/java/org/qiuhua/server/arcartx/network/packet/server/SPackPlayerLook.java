package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

public class SPackPlayerLook implements ServerPacket {

    @SerializedName(value="yaw")
    private final float target;

    public SPackPlayerLook(float target) {
        this.target = target;
    }

}
