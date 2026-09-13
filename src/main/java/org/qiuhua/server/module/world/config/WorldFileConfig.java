package org.qiuhua.server.module.world.config;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorldFileConfig implements IConfig {

    public static final Map<String, WorldConfigData> allWorldConfigData = new HashMap<>();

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
        allWorldConfigData.clear();
        List<String> subFilesName = FileUtils.loadSubFilesName("worlds");
        subFilesName.forEach(worldName -> {
            if(!(new File(FileUtils.getDataFolder() , "worlds/" + worldName + "/settings.yml").exists())){
                FileUtils.copyResourceToFile("worlds/settings.yml", new File(FileUtils.getDataFolder(), "worlds/" + worldName));
            }
            WorldConfigData worldConfigData = new WorldConfigData("worlds/" + worldName, worldName);
            allWorldConfigData.put(worldName, worldConfigData);
        });
        MSLogger.info("加载世界配置 {} 个", allWorldConfigData.size());
    }





}