package org.qiuhua.server.arcartx.core.config.hologram.world;

import lombok.Getter;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class HologramLocationFolder implements IConfig {


    @Getter
    public static final Map<String, HologramLocationElement> hologramLocation = new HashMap<>();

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
        hologramLocation.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/hologram/location").exists())){
            FileUtils.saveResource("arcartx/hologram/location/世界全息示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/hologram/location");
        map.forEach((key, config) -> {
            for(String hologramId : config.getKeys(false)){
                HologramLocationElement hologramEntityElement = new HologramLocationElement(config.getConfigurationSection(hologramId));
                hologramLocation.put(hologramId, hologramEntityElement);
            }
        });
        MSLogger.info("加载 {} 个世界全息配置", hologramLocation.size());
    }
}
