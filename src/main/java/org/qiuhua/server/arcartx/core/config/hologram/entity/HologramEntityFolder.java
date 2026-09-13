package org.qiuhua.server.arcartx.core.config.hologram.entity;

import lombok.Getter;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class HologramEntityFolder implements IConfig {


    @Getter
    public static final Map<String, HologramEntityElement> hologramEntity = new HashMap<>();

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
        hologramEntity.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/hologram/entity_heal_bar").exists())){
            FileUtils.saveResource("arcartx/hologram/entity_heal_bar/血条示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/hologram/entity_heal_bar");
        map.forEach((key, config) -> {
            for(String hologramId : config.getKeys(false)){
                HologramEntityElement hologramEntityElement = new HologramEntityElement(config.getConfigurationSection(hologramId));
                hologramEntity.put(hologramId, hologramEntityElement);
            }
        });
        MSLogger.info("加载 {} 个实体血条全息配置", hologramEntity.size());
    }
}
