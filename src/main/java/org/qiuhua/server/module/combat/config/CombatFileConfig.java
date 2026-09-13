package org.qiuhua.server.module.combat.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.combat.CombatManager;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Map;

public class CombatFileConfig implements IConfig {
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
        CombatManager.combatConfigDataMap.clear();
        //如果文件夹不在 才生成
        if(!(new File(FileUtils.getDataFolder() , "combat").exists())){
            FileUtils.saveResource("combat/示例战斗机制.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("combat");
        map.forEach((ymlId, config) -> {
            for (String key : config.getKeys(false)){
                if(CombatManager.combatConfigDataMap.containsKey(key)){
                    MSLogger.warn("出现重名战斗机制 {} 请注意修改,本次将越过该配置读取", key);
                    continue;
                }
                ConfigurationSection section = config.getConfigurationSection(key);
                CombatConfigData combatConfigData = new CombatConfigData(key, section);
                CombatManager.combatConfigDataMap.put(key, combatConfigData);
            }
        });
        MSLogger.info("加载战斗机制 {} 个",  CombatManager.combatConfigDataMap.size());
    }


}
