package org.qiuhua.server.arcartx.core.config.font;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class FontIconFolder implements IConfig {


    public static final HashMap<String, FontIcon> fontIcons = new HashMap<>();

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        fontIcons.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/font_icon").exists())){
            FileUtils.saveResource("arcartx/font_icon/文字图标示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/font_icon");
        map.values().forEach(config -> {
            for(String key : config.getKeys(false)){
                int id = config.getInt(key + ".id");
                String path = config.getString(key + ".path");
                double proportion = config.getDouble(key + ".proportion", 0.8);
                fontIcons.put(key, new FontIcon(id, proportion, path));
            }
        });
        MSLogger.info("加载 {} 个字体图标", fontIcons.size());
    }



}
