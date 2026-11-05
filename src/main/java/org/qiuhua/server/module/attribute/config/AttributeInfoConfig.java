package org.qiuhua.server.module.attribute.config;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.attribute.AttributeDataConfig;
import org.qiuhua.server.module.attribute.AttributeManager;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;

public class AttributeInfoConfig implements IConfig {

    @Override
    public void reload() {
        load();
    }

    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "attribute/attributes.yml").exists())){
            FileUtils.saveResource("attribute/attributes.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("attribute/attributes.yml");
        int i = 0;
        for (String key : config.getKeys(false)){
            AttributeDataConfig attributeDataConfig = new AttributeDataConfig(config.getConfigurationSection(key), key);
            AttributeManager.register(key, attributeDataConfig);
            i++;
        }
        AttributeManager.refreshMappingPlan();
        MSLogger.info("加载属性 {} 个", i);
    }




}
