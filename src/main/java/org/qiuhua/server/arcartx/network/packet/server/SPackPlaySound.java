package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackPlaySound implements ServerPacket {

    @SerializedName(value="path")
    private String path;

    @SerializedName(value="x")
    private int x;

    @SerializedName(value="y")
    private int y;

    @SerializedName(value="z")
    private int z;

    @SerializedName(value="soundCategory")
    private String soundCategory;

    @SerializedName(value="distOrRoll")
    private int distOrRoll;

    @SerializedName(value="pitch")
    private double pitch;

    @SerializedName(value="keepTime")
    private int keepTime;

    @SerializedName(value="key")
    private String key;

    @SerializedName(value="stop")
    private boolean stop;

    public SPackPlaySound(String key, boolean stop) {
        this.key = key;
        this.stop = stop;
    }

    public SPackPlaySound(String key, String path, int x, int y, int z, String soundCategory, int distOrRoll, double pitch, int keepTime) {
        this.key = key;
        this.path = path;
        this.x = x;
        this.y = y;
        this.z = z;
        this.soundCategory = soundCategory;
        this.distOrRoll = distOrRoll;
        this.pitch = pitch;
        this.keepTime = keepTime;
    }

    public SPackPlaySound(String path, int x, int y, int z, String soundCategory, int distOrRoll, double pitch, int keepTime) {
        this.key = "";
        this.path = path;
        this.x = x;
        this.y = y;
        this.z = z;
        this.soundCategory = soundCategory;
        this.distOrRoll = distOrRoll;
        this.pitch = pitch;
        this.keepTime = keepTime;
    }



}
