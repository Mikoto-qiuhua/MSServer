package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

import java.util.UUID;

public class SPackAdyeshachJoin implements ServerPacket {

    @SerializedName(value="uuid")
    private final UUID uuid;

    public SPackAdyeshachJoin(UUID uuid) {
        this.uuid = uuid;
    }

}