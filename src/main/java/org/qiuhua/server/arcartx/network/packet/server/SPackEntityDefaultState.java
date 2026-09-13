package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackEntityDefaultState implements ServerPacket {
    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="name")
    private final String name;

    @SerializedName(value="state")
    private final String state;

    public SPackEntityDefaultState(UUID uuid, String name, String state) {
        this.uuid = uuid;
        this.name = name;
        this.state = state;
    }
}
