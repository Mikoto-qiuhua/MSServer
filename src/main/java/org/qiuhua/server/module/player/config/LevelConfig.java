package org.qiuhua.server.module.player.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.player.level.LevelDefinition;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 等级规则配置，所有玩家共享同一份解析后的定义。
 */
public class LevelConfig implements IConfig {

    public static final Map<String, LevelDefinition> definitions = new HashMap<>();

    /**
     * 重载等级配置。
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载并校验等级配置。
     */
    @Override
    public void load() {
        definitions.clear();
        if(!new File(FileUtils.getDataFolder(), "player/levels/示例等级.yml").exists()) {
            FileUtils.saveResource("player/levels/示例等级.yml", false);
        }

        Map<String, YamlConfiguration> files = FileUtils.loadFiles("player/levels");
        for(Map.Entry<String, YamlConfiguration> entry : files.entrySet()) {
            if(definitions.containsKey(entry.getKey())) {
                MSLogger.warn("重复的等级配置 {},本次将越过该配置读取", entry.getKey());
                continue;
            }
            try {
                LevelDefinition def = new LevelDefinition(entry.getKey(), entry.getValue());
                definitions.put(entry.getKey(), def);
            }catch(IllegalArgumentException exception){
                MSLogger.error("等级配置 {} 加载失败,跳过该配置", exception, entry.getKey());
            }
        }
        MSLogger.info("加载等级配置 {} 个", definitions.size());
    }

}
