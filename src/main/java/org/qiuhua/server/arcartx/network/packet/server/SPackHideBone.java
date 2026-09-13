package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackHideBone implements ServerPacket {
    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="bone")
    private final String bone;

    @SerializedName(value="hide")
    private final boolean hide;

    public SPackHideBone(UUID uuid, String bone, boolean hide) {
        this.uuid = uuid;
        this.bone = bone;
        this.hide = hide;
    }
}
