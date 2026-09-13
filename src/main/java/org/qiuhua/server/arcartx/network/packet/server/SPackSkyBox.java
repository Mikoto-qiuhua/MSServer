package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackSkyBox implements ServerPacket {

    @SerializedName(value="path")
    private final String path;

    @SerializedName(value="forceNoCloud")
    private final boolean forceNoCloud;

    @SerializedName(value="clear")
    private final boolean clear;

    public SPackSkyBox(String path, boolean forceNoCloud, boolean clear) {
        this.path = path;
        this.forceNoCloud = forceNoCloud;
        this.clear = clear;
    }
}
