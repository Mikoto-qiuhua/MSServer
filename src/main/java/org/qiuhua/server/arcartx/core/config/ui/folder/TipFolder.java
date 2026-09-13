package org.qiuhua.server.arcartx.core.config.ui.folder;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.arcartx.core.config.ui.type.Tip;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class TipFolder implements IConfig {


    /**
     * 全部的tip配置
     */
    public static final Map<String, Tip> tips = new HashMap<>();

    /**
     *
     */
    @Override
    public void reload() {
        load();
    }

    /**
     *
     */
    @Override
    public void load() {
        tips.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/tooltip").exists())){
            FileUtils.saveResource("arcartx/tooltip/示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/tooltip");
        map.forEach((key, config) -> {
            if(tips.containsKey(key)){
                MSLogger.warn("出现重名Tip配置 {} 请注意修改,本次将越过该配置读取", key);
                return;
            }
            Tip tip = new Tip(key, config);
            tips.put(key, tip);
        });
        MSLogger.info("加载 {} 个TIP", tips.size());


    }
}
