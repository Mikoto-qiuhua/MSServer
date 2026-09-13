package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackExecuteScript implements ServerPacket {

    @SerializedName(value="code")
    private final String code;

    @SerializedName(value="packet")
    private final boolean async;

    public SPackExecuteScript(String code, boolean async) {
        this.code = code;
        this.async = async;
    }
}
