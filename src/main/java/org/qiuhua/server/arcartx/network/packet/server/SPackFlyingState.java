package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

import java.util.UUID;

public class SPackFlyingState implements ServerPacket {

    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="flying")
    private final boolean flying;

    public SPackFlyingState(UUID uuid, boolean flying) {
        this.uuid = uuid;
        this.flying = flying;
    }
}
