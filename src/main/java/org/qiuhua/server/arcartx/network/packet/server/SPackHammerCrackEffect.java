package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

@Getter
public final class SPackHammerCrackEffect implements ServerPacket {
    @SerializedName("x")
    private final int x;

    @SerializedName("y")
    private final int y;

    @SerializedName("z")
    private final int z;

    @SerializedName("radius")
    private final float radius;

    @SerializedName("depth")
    private final float depth;

    @SerializedName("in")
    private final int in;

    @SerializedName("keep")
    private final int keep;

    @SerializedName("out")
    private final int out;

    @SerializedName("mode")
    private final int mode;

    public SPackHammerCrackEffect(int x, int y, int z, float radius, float depth, int in, int keep, int out, int mode) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
        this.depth = depth;
        this.in = in;
        this.keep = keep;
        this.out = out;
        this.mode = mode;
    }
}
