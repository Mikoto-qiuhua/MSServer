package org.qiuhua.server.arcartx.core.config.animation;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.ToString;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@ToString
public class ControllerElement {

    @SerializedName(value="initial_state")
    @Getter
    private final String initialState;

    @SerializedName(value="states")
    @Getter
    private final LinkedHashMap<String, State> states = new LinkedHashMap<>();

    public ControllerElement(ConfigurationSection config){
        this.initialState = config.getString("initial_state", "idle");
        //这里处理状态节点
        ConfigurationSection statesSection = config.getConfigurationSection("states");
        if(statesSection != null){
            for(String stateId : statesSection.getKeys(false)){
                states.put(stateId, new State(statesSection.getConfigurationSection(stateId)));
            }
        }
    }

}
