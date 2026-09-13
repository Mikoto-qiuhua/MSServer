package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackWaypointCreate implements ServerPacket {
    @SerializedName(value="id")
    private final String id;

    @SerializedName(value="title")
    private final String title;

    @SerializedName(value="dataId")
    private final String dataId;

    @SerializedName(value="x")
    private final double x;

    @SerializedName(value="y")
    private final double y;

    @SerializedName(value="z")
    private final double z;

    public SPackWaypointCreate(String id, String title, String dataId, double x, double y, double z) {
        this.id = id;
        this.title = title;
        this.dataId = dataId;
        this.x = x;
        this.y = y;
        this.z = z;
    }
}
