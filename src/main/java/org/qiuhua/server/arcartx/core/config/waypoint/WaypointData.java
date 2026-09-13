package org.qiuhua.server.arcartx.core.config.waypoint;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class WaypointData {

    @SerializedName(value="normal")
    @Getter
    private final String normalTexture;

    @SerializedName(value="left")
    @Getter
    private final String left;

    @SerializedName(value="right")
    @Getter
    private final String right;

    @SerializedName(value="width")
    @Getter
    private final double width;

    @SerializedName(value="height")
    @Getter
    private final double height;

    @SerializedName(value="font")
    @Getter
    private final String font;

    @SerializedName(value="fontSize")
    @Getter
    private final int fontSize;

    @SerializedName(value="icon")
    @Getter
    private final String icon;

    public WaypointData(ConfigurationSection config){
        this.normalTexture = config.getString("normal", "");
        this.left = config.getString("left", "");
        this.right = config.getString("right", "");
        this.width = config.getDouble("width", 40);
        this.height = config.getDouble("height", 40);
        this.font = config.getString("font", "");
        this.fontSize = config.getInt("fontSize", 16);
        this.icon = config.getString("icon", "");
    }


}
