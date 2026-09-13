package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

public class SPackFirstPersonAnimation implements ServerPacket {

    @SerializedName(value="name")
    private String name;
    @SerializedName(value="count")
    private int count;
    @SerializedName(value="speed")
    private double speed;
    @SerializedName(value="countMode")
    private boolean countOf;

    public SPackFirstPersonAnimation(String name, int count, double speed, boolean countOf) {
        this.name = name;
        this.count = count;
        this.speed = speed;
        this.countOf = countOf;
    }
}
