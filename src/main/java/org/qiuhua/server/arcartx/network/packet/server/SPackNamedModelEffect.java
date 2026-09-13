package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;

public class SPackNamedModelEffect  implements ServerPacket {
    @SerializedName("identifier")
    private String identifier;

    @SerializedName("modelID")
    private String modelID;

    @SerializedName("animation")
    private String animation;

    @SerializedName("speed")
    private double speed;

    @SerializedName("scale")
    private final float scale;

    @SerializedName("keepTime")
    private final int keepTime;

    @SerializedName("glow")
    private final boolean glow;

    @SerializedName("position")
    private final EffectPosition position;

    public SPackNamedModelEffect(String identifier, String modelID, String animation, double speed, float scale, int keepTime, boolean glow, EffectPosition position) {
        this.identifier = identifier;
        this.modelID = modelID;
        this.animation = animation;
        this.speed = speed;
        this.scale = scale;
        this.keepTime = keepTime;
        this.glow = glow;
        this.position = position;
    }

    public SPackNamedModelEffect(String identifier, String modelID, String animation, double speed, EffectPosition position) {
        this(identifier, modelID, animation, speed, 0.0f, 0, false, position);
    }
}
