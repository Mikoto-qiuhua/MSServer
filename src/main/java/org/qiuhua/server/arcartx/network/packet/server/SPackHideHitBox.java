package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackHideHitBox implements ServerPacket {

    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="hide")
    private final boolean hide;

    public SPackHideHitBox( UUID uuid, boolean hide) {
        this.uuid = uuid;
        this.hide = hide;
    }
}
