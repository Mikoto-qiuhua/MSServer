package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackSetUse implements ServerPacket {
    @SerializedName(value="enable")
    private final boolean enable;

    public SPackSetUse(boolean enable) {
        this.enable = enable;
    }
}
