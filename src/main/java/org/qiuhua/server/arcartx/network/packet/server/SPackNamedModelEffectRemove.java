package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackNamedModelEffectRemove implements ServerPacket {

    @SerializedName(value="identifier")
    private final String identifier;

    public SPackNamedModelEffectRemove(String identifier) {
        this.identifier = identifier;
    }
}
