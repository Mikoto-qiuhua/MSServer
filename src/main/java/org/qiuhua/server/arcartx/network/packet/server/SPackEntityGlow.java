package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackEntityGlow implements ServerPacket {

    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="cmd")
    private final String cmd;

    @SerializedName(value="data")
    private final String data;

    public SPackEntityGlow(UUID uuid, String cmd, String data) {
        this.uuid = uuid;
        this.cmd = cmd;
        this.data = data;
    }

}
