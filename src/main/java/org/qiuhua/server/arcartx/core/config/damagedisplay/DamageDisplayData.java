package org.qiuhua.server.arcartx.core.config.damagedisplay;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.List;

public class DamageDisplayData {

    @SerializedName(value="textureWidth")
    @Getter
    private final double textureWidth;

    @SerializedName(value="textureHeight")
    @Getter
    private final double textureHeight;

    @SerializedName(value="textures")
    @Getter
    private final List<String> textures;

    @SerializedName(value="randomMax")
    @Getter
    private final double randomMax;

    @SerializedName(value="randomMin")
    @Getter
    private final double randomMin;

    @SerializedName(value="decimalPlaces")
    @Getter
    private final int decimalPlaces;


    public DamageDisplayData(ConfigurationSection config){
        textureWidth = config.getDouble("textureWidth", 32);
        textureHeight = config.getDouble("textureHeight", 32);
        textures = config.getStringList("textures");
        randomMax = config.getDouble("randomMax", 1);
        randomMin = config.getDouble("randomMin", 0);
        decimalPlaces = config.getInt("decimalPlaces", 2);
    }



}
