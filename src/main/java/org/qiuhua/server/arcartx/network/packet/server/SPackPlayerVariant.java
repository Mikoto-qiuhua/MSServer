package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

import java.util.UUID;

public class SPackPlayerVariant implements ServerPacket {
    @SerializedName(value="uuid")
    private final UUID target;

    @SerializedName(value="variant")
    private final String variant;

    public SPackPlayerVariant(UUID target, String variant) {
        this.target = target;
        this.variant = variant;
    }
}
