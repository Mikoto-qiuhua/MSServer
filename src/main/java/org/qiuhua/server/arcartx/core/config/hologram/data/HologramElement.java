package org.qiuhua.server.arcartx.core.config.hologram.data;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.HashMap;
import java.util.Map;

public class HologramElement {


    @SerializedName(value="type")
    @Getter
    private final String type;

    @SerializedName(value="attribute")
    @Getter
    private final Map<String, Object> attributes = new HashMap();


    public HologramElement(ConfigurationSection config){
        type = config.getString("type", "");
        ConfigurationSection attrConfig = config.getConfigurationSection("attribute");
        if (attrConfig != null) {
            for (String key : attrConfig.getKeys(false)) {
                Object value = attrConfig.get(key);
                attributes.put(key, value);
            }
        }
    }

}
