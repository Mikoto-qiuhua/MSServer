package org.qiuhua.server.arcartx.core.config.model;

import lombok.Getter;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class EntityModelFolder  implements IConfig {


    @Getter
    public static final Map<String, EntityModelData> entityModelData = new HashMap<>();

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
        entityModelData.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/entity_model").exists())){
            FileUtils.saveResource("arcartx/entity_model/实体模型示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/entity_model");
        map.forEach((key, config) -> {
            for(String id : config.getKeys(false)){
                entityModelData.put(id, new EntityModelData(config.getConfigurationSection(id)));
            }
        });
        MSLogger.info("加载 {} 个实体模型配置", entityModelData.size());
    }
}
