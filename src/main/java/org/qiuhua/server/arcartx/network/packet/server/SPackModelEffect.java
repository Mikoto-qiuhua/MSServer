package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;

public final class SPackModelEffect implements ServerPacket {
    @SerializedName("modelID")
    private String modelID;

    @SerializedName("scale")
    private final float scale;

    @SerializedName("keepTime")
    private final int keepTime;

    @SerializedName("glow")
    private final boolean glow;

    @SerializedName("position")
    private final EffectPosition position;

    public SPackModelEffect(String modelID, float scale, int keepTime, boolean glow, EffectPosition position) {
        this.modelID = modelID;
        this.scale = scale;
        this.keepTime = keepTime;
        this.glow = glow;
        this.position = position;
    }

    public SPackModelEffect(EffectPosition position) {
        this(null, 0.0f, 0, false, position);
    }
}
