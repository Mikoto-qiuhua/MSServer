package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public final class SPackEntityModel implements ServerPacket {
    @SerializedName("target")
    private final UUID target;

    @SerializedName("model")
    private final String model;

    @SerializedName("scale")
    private final double scale;

    @SerializedName("reset")
    private final boolean reset;

    public SPackEntityModel(UUID target, String model, double scale, boolean reset) {
        this.target = target;
        this.model = model;
        this.scale = scale;
        this.reset = reset;
    }

    public SPackEntityModel(UUID target, String model, double scale) {
        this(target, model, scale, true);
    }
}
