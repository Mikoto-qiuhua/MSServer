package org.qiuhua.server.arcartx.core.config.hologram.world;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class HologramLocationElement {

    @SerializedName(value= "world")
    @Getter
    private final String world;

    @SerializedName(value="x")
    @Getter
    private final double x;

    @SerializedName(value="y")
    @Getter
    private final double y;

    @SerializedName(value="z")
    @Getter
    private final double z;

    @SerializedName(value="yaw")
    @Getter
    private final float yaw;

    @SerializedName(value="pitch")
    @Getter
    private final float pitch;

    @SerializedName(value="follow")
    @Getter
    private final boolean follow;

    @SerializedName(value="hologram")
    @Getter
    private final String hologram;

    public HologramLocationElement(ConfigurationSection config){
        this.world = config.getString("world", "world");
        this.x = config.getDouble("x", 1);
        this.y = config.getDouble("y", 1);
        this.z = config.getDouble("z", 1);
        this.yaw = (float) config.getDouble("yaw", 50);
        this.pitch = (float) config.getDouble("pitch", 90);
        this.follow = config.getBoolean("follow", false);
        this.hologram = config.getString("hologram", "");
    }

}
