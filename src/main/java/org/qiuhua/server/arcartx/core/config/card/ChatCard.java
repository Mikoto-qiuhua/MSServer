package org.qiuhua.server.arcartx.core.config.card;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.config.ui.Control;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

public class ChatCard {

    @SerializedName(value="id")
    @Getter
    private final String id;
    @SerializedName(value="root_control")
    @Getter
    private Control controls;


    public ChatCard(String id, YamlConfiguration config){
        this.id = id;
        ConfigurationSection controlSection = config.getConfigurationSection("root_control");
        if(controlSection != null){
            this.controls = Control.parseControl(controlSection);
        }
    }
}
