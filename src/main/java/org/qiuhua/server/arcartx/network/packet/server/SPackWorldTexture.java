package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.effect.data.EffectPosition;
import org.qiuhua.server.arcartx.core.effect.data.WorldTextureBuilder;

public class SPackWorldTexture implements ServerPacket {

    @SerializedName(value="id")
    private final String id;

    @SerializedName(value="builder")
    private final WorldTextureBuilder builder;

    @SerializedName(value="position")
    private final EffectPosition effectPosition;

    public SPackWorldTexture(String id, WorldTextureBuilder builder, EffectPosition effectPosition) {
        this.id = id;
        this.builder = builder;
        this.effectPosition = effectPosition;
    }

}
