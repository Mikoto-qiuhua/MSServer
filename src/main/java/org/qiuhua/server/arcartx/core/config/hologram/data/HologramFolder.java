package org.qiuhua.server.arcartx.core.config.hologram.data;

import lombok.Getter;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class HologramFolder implements IConfig {


    @Getter
    public static final Map<String, Hologram> hologramData = new HashMap<>();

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
        hologramData.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/hologram/data").exists())){
            FileUtils.saveResource("arcartx/hologram/data/全息示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/hologram/data");
        map.forEach((key, config) -> {
            Hologram hologram = new Hologram(key,config);
            hologramData.put(key, hologram);
        });
        MSLogger.info("加载 {} 个全息配置", hologramData.size());
    }
}
