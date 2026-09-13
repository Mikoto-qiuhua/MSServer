package org.qiuhua.server.arcartx.core.config.itemeffect;

import org.qiuhua.server.Main;
import org.qiuhua.server.arcartx.core.config.damagedisplay.DamageDisplayData;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ItemEffectFolder implements IConfig {


    public static final Map<String, ItemEffectData> itemEffectData = new HashMap<>();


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
        itemEffectData.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/item_effect").exists())){
            FileUtils.saveResource("arcartx/item_effect/物品额外显示示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/item_effect");
        map.values().forEach(config -> {
            for(String key : config.getKeys(false)){
                ConfigurationSection keySection = config.getConfigurationSection(key);
                ItemEffectData itemEffectData1 = new ItemEffectData(keySection);
                itemEffectData.put(key, itemEffectData1);
            }
        });
        MSLogger.info("加载 {} 个物品额外显示配置", itemEffectData.size());
    }
}
