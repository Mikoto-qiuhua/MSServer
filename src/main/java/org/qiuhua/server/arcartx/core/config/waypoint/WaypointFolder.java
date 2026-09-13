package org.qiuhua.server.arcartx.core.config.waypoint;

import lombok.Getter;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class WaypointFolder implements IConfig {


    @Getter
    public static final Map<String, WaypointData> waypoint = new HashMap<>();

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
        waypoint.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/waypoint").exists())){
            FileUtils.saveResource("arcartx/waypoint/路标示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/waypoint");
        map.forEach((key, config) -> {
            for(String id : config.getKeys(false)){
                waypoint.put(id, new WaypointData(config.getConfigurationSection(id)));
            }
        });
        MSLogger.info("加载 {} 个路标配置", waypoint.size());
    }
}
