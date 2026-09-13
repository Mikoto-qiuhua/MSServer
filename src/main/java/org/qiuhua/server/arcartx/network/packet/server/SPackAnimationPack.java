package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

import java.util.UUID;

public class SPackAnimationPack implements ServerPacket {

    @SerializedName(value="uuid")
    private final UUID target;

    @SerializedName(value="packId")
    private final String packId;

    public SPackAnimationPack(UUID target, String packId) {
        this.target = target;
        this.packId = packId;
    }

}
