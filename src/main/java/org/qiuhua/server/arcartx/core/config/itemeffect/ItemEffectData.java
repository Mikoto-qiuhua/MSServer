package org.qiuhua.server.arcartx.core.config.itemeffect;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.HashMap;
import java.util.Map;

public class ItemEffectData {

    @SerializedName(value="matchKey")
    @Getter
    private final String matchKey;

    @SerializedName(value="matchValue")
    @Getter
    private final String matchValue;

    @SerializedName(value="before")
    @Getter
    private final boolean before;

    @SerializedName(value="attribute")
    @Getter
    private final Map<String, String> attribute = new HashMap<>();


    public ItemEffectData(ConfigurationSection config){
        matchKey = config.getString("matchKey", "");
        matchValue = config.getString("matchValue", "");
        before = config.getBoolean("before", true);
        ConfigurationSection attributeSection = config.getConfigurationSection("attribute");
        if(attributeSection != null){
            for(String key : attributeSection.getKeys(false)){
                attribute.put(key, attributeSection.getString(key));
            }
        }
    }

}
