package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackSlotDebug implements ServerPacket {
    @SerializedName(value="enable")
    private final boolean enable;

    public SPackSlotDebug(boolean enable) {
        this.enable = enable;
    }
}
