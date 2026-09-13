package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

@Getter
public final class SPackBlockAnimation implements ServerPacket {
    @SerializedName("x")
    private final int x;

    @SerializedName("y")
    private final int y;

    @SerializedName("z")
    private final int z;

    @SerializedName("animation")
    private final String animation;

    @SerializedName("speed")
    private final double speed;

    @SerializedName("transitionTime")
    private final int transitionTime;

    @SerializedName("keepTime")
    private final long keepTime;

    public SPackBlockAnimation(int x, int y, int z, String animation, double speed, int transitionTime, long keepTime) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.animation = animation;
        this.speed = speed;
        this.transitionTime = transitionTime;
        this.keepTime = keepTime;
    }
}
