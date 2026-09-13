package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public final class SPackShake implements ServerPacket {
    @SerializedName("duration")
    private final int duration;

    @SerializedName("amplitude")
    private final int amplitude;

    public SPackShake(int duration, int amplitude) {
        this.duration = duration;
        this.amplitude = amplitude;
    }

    public SPackShake(int duration) {
        this(duration, 14);
    }
}
