package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackItemCoolDown implements ServerPacket {
    @SerializedName(value="key")
    private final String key;

    @SerializedName(value="time")
    private final long time;

    public SPackItemCoolDown(String key, long time) {
        this.key = key;
        this.time = time;
    }
}
