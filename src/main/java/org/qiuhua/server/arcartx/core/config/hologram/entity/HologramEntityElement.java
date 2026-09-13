package org.qiuhua.server.arcartx.core.config.hologram.entity;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.List;

public class HologramEntityElement {

    @SerializedName(value="match")
    @Getter
    private final List<String> match;

    @SerializedName(value="keepTime")
    @Getter
    private final long keepTime;

    @SerializedName(value="fadeTime")
    @Getter
    private final long fadeTime;

    @SerializedName(value="hologram")
    @Getter
    private final String hologram;


    public HologramEntityElement(ConfigurationSection config){
        this.match = config.getStringList("match");
        this.keepTime = config.getLong("keepTime", 2000L);
        this.fadeTime = config.getLong("fadeTime", 500L);
        this.hologram = config.getString("hologram", "");
    }


}
