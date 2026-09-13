package org.qiuhua.server.arcartx.core.config.bossbar;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.config.ui.Control;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

public class BossBar {


    @SerializedName(value="id")
    @Getter
    private final String id;

    @SerializedName(value="bossbar")
    @Getter
    private final BossBarData bossBarData;

    @SerializedName(value="root_control")
    @Getter
    private Control controls;


    public BossBar(String id, YamlConfiguration config){
        this.id = id;
        this.bossBarData = new BossBarData(config);
        ConfigurationSection controlSection = config.getConfigurationSection("root_control");
        if(controlSection != null){
            this.controls = Control.parseControl(controlSection);
        }
    }

}
