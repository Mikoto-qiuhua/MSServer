package org.qiuhua.server.arcartx.core.config.model;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

public class EntityModelData {

    @SerializedName(value="matchName")
    @Getter
    private final String matchName;

    @SerializedName(value="modelID")
    @Getter
    private final String modelID;

    @SerializedName(value="scale")
    @Getter
    private final double scale;

    @SerializedName(value="hideNameTag")
    @Getter
    private final boolean hideNameTag;

    @SerializedName(value="virtualWidth")
    @Getter
    private final double width;

    @SerializedName(value="virtualHeight")
    @Getter
    private final double height;

    @SerializedName(value="renderAlways")
    @Getter
    private final boolean renderAlways;

    @SerializedName(value="hurtColor")
    @Getter
    private final boolean hurtColor;

    public EntityModelData(ConfigurationSection config){
        this.matchName = config.getString("matchName", "");
        this.modelID = config.getString("modelID", "");
        this.scale = config.getDouble("scale", 1);
        this.hideNameTag = config.getBoolean("hideNameTag", false);
        this.width = config.getDouble("virtualWidth", -1);
        this.height = config.getDouble("virtualHeight", -1);
        this.renderAlways = config.getBoolean("renderAlways", false);
        this.hurtColor = config.getBoolean("hurtColor", true);
    }

}
