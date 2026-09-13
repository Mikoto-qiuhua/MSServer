package org.qiuhua.server.arcartx.core.config.camera;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class CameraPresetFolder implements IConfig {


    public static final HashMap<String, CameraElement> cameraPresets = new HashMap<>();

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
        cameraPresets.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/camera/preset").exists())){
            FileUtils.saveResource("arcartx/camera/preset/相机预设示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/camera/preset");
        map.values().forEach(config -> {
            for(String key : config.getKeys(false)){
                cameraPresets.put(key, new CameraElement(config.getConfigurationSection(key)));
            }
        });
        MSLogger.info("加载 {} 个相机预设配置", cameraPresets.size());
    }



}
