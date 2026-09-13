package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackWaypointRemove implements ServerPacket {
    @SerializedName(value="id")
    private final String id;

    @SerializedName(value="regex")
    private final boolean regex;

    @SerializedName(value="clear")
    private final boolean clear;

    public SPackWaypointRemove(String id, boolean regex, boolean clear) {
        this.id = id;
        this.regex = regex;
        this.clear = clear;
    }
}
