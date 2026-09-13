package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackLockView implements ServerPacket {

    @SerializedName(value="lock")
    private final int lock;

    public SPackLockView(int lock) {
        this.lock = lock;
    }

}