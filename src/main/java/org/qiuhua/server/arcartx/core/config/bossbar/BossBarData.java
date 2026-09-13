package org.qiuhua.server.arcartx.core.config.bossbar;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.ArrayList;

public class BossBarData {


    @SerializedName(value="match")
    @Getter
    private ArrayList<String> match = new ArrayList();

    public BossBarData(YamlConfiguration config){
        match.addAll(config.getStringList("bossbar.match"));
    }


}
