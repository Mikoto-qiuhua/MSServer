package org.qiuhua.server.module.monster.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.monster.MonsterManager;
import org.qiuhua.server.module.monster.MonsterType;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class MonsterFileConfig implements IConfig {

    /**
     * 全部已经加载的怪物配置
     */
    public static final Map<String, MonsterConfig>  monsterConfigTemplates = new HashMap<>();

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
        monsterConfigTemplates.clear();
        if(!(new File(FileUtils.getDataFolder() , "monster").exists())){
            FileUtils.saveResource("monster/训练假人.yml", false);
            FileUtils.saveResource("monster/NPC实体.yml", false);
            FileUtils.saveResource("monster/默认怪物.yml", false);
            FileUtils.saveResource("monster/采集物实体.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("monster");

        map.forEach((ymlId, config) -> {
            if(monsterConfigTemplates.containsKey(ymlId)){
                MSLogger.warn("重复的怪物配置 {}", ymlId);
                return;
            }

            String type = config.getString("Type", "");
            MonsterType monsterType = MonsterType.parse(type);
            if(monsterType == null){
                MSLogger.warn("怪物 {} 使用了不受支持的怪物类型 {}", ymlId, type);
                return;
            }
            try {
                MonsterConfig monsterConfig = new MonsterConfig(ymlId, monsterType, config);
                monsterConfigTemplates.put(ymlId, monsterConfig);
            }catch(IllegalArgumentException exception){
                MSLogger.error("怪物 {} 加载失败,跳过该配置", exception, ymlId);
            }
        });
        MSLogger.info("加载怪物配置 {} 个",  monsterConfigTemplates.size());
    }




}
