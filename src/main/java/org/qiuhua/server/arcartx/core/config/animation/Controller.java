package org.qiuhua.server.arcartx.core.config.animation;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.ToString;
import org.qiuhua.server.Main;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.LinkedHashMap;

@ToString
public class Controller {


    @SerializedName(value="root")
    @Getter
    private final LinkedHashMap<String, ControllerElement> controllers = new LinkedHashMap<>();

    public Controller(YamlConfiguration config){
        for(String controllerId : config.getKeys(false)){
            ConfigurationSection controllerSection = config.getConfigurationSection(controllerId);
            ControllerElement controllerElement = new ControllerElement(controllerSection);
            controllers.put(controllerId, controllerElement);
        }
    }
}
