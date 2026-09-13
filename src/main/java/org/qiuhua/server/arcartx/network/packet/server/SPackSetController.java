package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackSetController implements ServerPacket {
    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="controller")
    private final String controller;

    public SPackSetController(UUID uuid, String controller) {
        this.uuid = uuid;
        this.controller = controller;
    }
}
