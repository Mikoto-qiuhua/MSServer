package org.qiuhua.server.arcartx.core.config.animation;

import lombok.Getter;
import org.qiuhua.server.Main;
import org.qiuhua.server.arcartx.core.controller.ControllerRegistry;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ControllerFolder implements IConfig {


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
        ControllerRegistry.controllers.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/controller").exists())){
            FileUtils.saveResource("arcartx/controller/动作控制器示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/controller");
        map.forEach((key, config) -> {
            Controller controller = new Controller(config);
            ControllerRegistry.controllers.put(key, controller);
        });
        MSLogger.info("加载动作控制器 {} 个", ControllerRegistry.controllers.size());
    }
}
