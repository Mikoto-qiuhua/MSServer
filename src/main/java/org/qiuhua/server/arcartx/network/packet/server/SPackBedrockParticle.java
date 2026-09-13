package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;

public class SPackBedrockParticle implements ServerPacket {
    @SerializedName(value="particleID")
    private String particleID;
    @SerializedName(value="position")
    private final EffectPosition position;

    public SPackBedrockParticle(String particleID, EffectPosition position) {
        this.particleID = particleID;
        this.position = position;
    }
}
