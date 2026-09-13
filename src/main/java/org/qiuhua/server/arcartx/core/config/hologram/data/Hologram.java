package org.qiuhua.server.arcartx.core.config.hologram.data;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class Hologram {

    @SerializedName(value="id")
    @Getter
    private final String id;

    @SerializedName(value="width")
    @Getter
    private final int width;

    @SerializedName(value="height")
    @Getter
    private final int height;

    @SerializedName(value="action")
    @Getter
    private final Map<String, String> actions = new HashMap<>();

    @SerializedName(value="element")
    @Getter
    private final LinkedHashMap<String, HologramElement> elements = new LinkedHashMap<>();

    public Hologram(String id, YamlConfiguration config){
        this.id = id;
        this.width = config.getInt("width");
        this.height = config.getInt("height");
        ConfigurationSection actionSection = config.getConfigurationSection("action");
        if(actionSection != null){
            for (String action : actionSection.getKeys(false)){
                actions.put(action, actionSection.getString(action));
            }
        }
        ConfigurationSection elementSection = config.getConfigurationSection("element");
        if(elementSection != null){
            for(String element : elementSection.getKeys(false)){
                HologramElement hologramElement = new HologramElement(elementSection.getConfigurationSection(element));
                elements.put(element, hologramElement);
            }
        }
    }

}
