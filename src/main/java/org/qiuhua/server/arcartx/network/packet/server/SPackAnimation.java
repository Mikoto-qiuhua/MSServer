package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackAnimation implements ServerPacket {
    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="animation")
    private final String animation;

    @SerializedName(value="speed")
    private final double speed;

    @SerializedName(value="transitionTime")
    private final int transitionTime;

    @SerializedName(value="keepTime")
    private final long keepTime;

    @SerializedName(value="hand")
    private final boolean hand;

    public SPackAnimation(UUID uuid, String animation, double speed, int transitionTime, long keepTime, boolean hand) {
        this.uuid = uuid;
        this.animation = animation;
        this.speed = speed;
        this.transitionTime = transitionTime;
        this.keepTime = keepTime;
        this.hand = hand;
    }
}
