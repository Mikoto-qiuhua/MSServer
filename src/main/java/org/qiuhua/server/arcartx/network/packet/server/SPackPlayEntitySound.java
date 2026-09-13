package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackPlayEntitySound implements ServerPacket {

    @SerializedName(value="path")
    private final String path;

    @SerializedName(value="entity")
    private final String entity;

    @SerializedName(value="soundCategory")
    private final String soundCategory;

    @SerializedName(value="distOrRoll")
    private final int distOrRoll;

    @SerializedName(value="pitch")
    private final double pitch;

    @SerializedName(value="keepTime")
    private final int keepTime;

    @SerializedName(value="name")
    private final String name;

    public SPackPlayEntitySound(String path, String entity, String soundCategory, int distOrRoll, double pitch, int keepTime, String name) {
        this.path = path;
        this.entity = entity;
        this.soundCategory = soundCategory;
        this.distOrRoll = distOrRoll;
        this.pitch = pitch;
        this.keepTime = keepTime;
        this.name = name;
    }

}
