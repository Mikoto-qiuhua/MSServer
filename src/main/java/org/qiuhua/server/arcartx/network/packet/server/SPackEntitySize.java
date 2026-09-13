package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackEntitySize implements ServerPacket {
    @SerializedName(value="target")
    private final UUID target;

    @SerializedName(value="width")
    private final double width;

    @SerializedName(value="height")
    private final double height;

    public SPackEntitySize(UUID target, double width, double height) {
        this.target = target;
        this.width = width;
        this.height = height;
    }
}
