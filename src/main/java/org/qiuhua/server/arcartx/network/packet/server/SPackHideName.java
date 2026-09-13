package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackHideName implements ServerPacket {

    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="hide")
    private final boolean hide;

    public SPackHideName(UUID uuid, boolean hide) {
        this.uuid = uuid;
        this.hide = hide;
    }
}
