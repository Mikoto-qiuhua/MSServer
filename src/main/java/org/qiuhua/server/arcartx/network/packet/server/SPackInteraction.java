package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackInteraction implements ServerPacket {
    @SerializedName(value="entityId")
    private final UUID entityId;

    @SerializedName(value="type")
    private final int type;

    public SPackInteraction(UUID entityId, int type) {
        this.entityId = entityId;
        this.type = type;
    }
}
