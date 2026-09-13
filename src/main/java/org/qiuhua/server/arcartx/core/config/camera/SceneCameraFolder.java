package org.qiuhua.server.arcartx.core.config.camera;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class SceneCameraFolder implements IConfig {


    public static final HashMap<String, SceneCamera> sceneCameras = new HashMap<>();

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
        sceneCameras.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/camera/scene").exists())){
            FileUtils.saveResource("arcartx/camera/scene/场景相机示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/camera/scene");
        map.forEach((key, value) -> {
            SceneCamera sceneCamera = new SceneCamera(value);
            sceneCameras.put(key, sceneCamera);
        });

        MSLogger.info("加载 {} 个场景相机配置", sceneCameras.size());
    }



}
