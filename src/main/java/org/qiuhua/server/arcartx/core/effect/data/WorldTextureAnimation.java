package org.qiuhua.server.arcartx.core.effect.data;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class WorldTextureAnimation {

    @SerializedName("type")
    @Getter
    private final String type;

    @SerializedName("delay")
    @Getter
    private final int delay;

    @SerializedName("from")
    @Getter
    private final double from;

    @SerializedName("to")
    @Getter
    private final double to;

    @SerializedName("duration")
    @Getter
    private final int duration;

    @SerializedName("loop")
    @Getter
    private final boolean loop;

    public WorldTextureAnimation(String type, int delay, double from, double to, int duration, boolean loop) {
        this.type = type;
        this.delay = delay;
        this.from = from;
        this.to = to;
        this.duration = duration;
        this.loop = loop;
    }

    public WorldTextureAnimation(String type, double from, double to, int duration, boolean loop) {
        this(type, 0, from, to, duration, loop);
    }

}
