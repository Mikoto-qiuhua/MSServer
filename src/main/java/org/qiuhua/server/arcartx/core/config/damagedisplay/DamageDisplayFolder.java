package org.qiuhua.server.arcartx.core.config.damagedisplay;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class DamageDisplayFolder implements IConfig {

    public static final Map<String, DamageDisplayData> damageDisplay = new HashMap<>();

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
        damageDisplay.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/damage_display").exists())){
            FileUtils.saveResource("arcartx/damage_display/伤害显示示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/damage_display");
        map.values().forEach(config -> {
            for(String key : config.getKeys(false)){
                ConfigurationSection keySection = config.getConfigurationSection(key);
                DamageDisplayData damageDisplayData = new DamageDisplayData(keySection);
                damageDisplay.put(key, damageDisplayData);
            }
        });
        MSLogger.info("加载 {} 个伤害显示配置", damageDisplay.size());
    }



}
