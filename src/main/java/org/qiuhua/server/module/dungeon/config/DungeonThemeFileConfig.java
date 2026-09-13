package org.qiuhua.server.module.dungeon.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.dungeon.AbstractDungeonTheme;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.dungeon.theme.DungeonThemeType;
import org.qiuhua.server.module.dungeon.theme.NORMALDungeonTheme;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Map;

public class DungeonThemeFileConfig implements IConfig {

    /**
     * 重载全部地牢主题配置。
     */
    @Override
    public void reload(){
        load();
    }

    /**
     * 释放示例主题并原子替换全部有效主题缓存。
     */
    @Override
    public void load(){
        if (!(new File(FileUtils.getDataFolder() , "dungeon/theme").exists())){
            FileUtils.saveResource("dungeon/theme/示例主题.yml", false);
        }
        DungeonManager.themeMap.clear();
        for(Map.Entry<String, YamlConfiguration> entry : FileUtils.loadFiles("dungeon/theme").entrySet()) {
            String themeId = entry.getKey();
            if(DungeonManager.themeMap.containsKey(themeId)) {
                MSLogger.warn("地牢主题ID {} 重复,本次将越过该配置读取", themeId);
            }
            DungeonThemeType themeType = DungeonThemeType.parse(entry.getValue().getString("ThemeType"));
            if(themeType == null) continue;

            AbstractDungeonTheme theme = switch (themeType) {
                case NORMAL -> new NORMALDungeonTheme(themeId, entry.getValue(), themeType);
            };

            DungeonManager.themeMap.put(themeId, theme);
        }

        MSLogger.info("加载地牢主题 {} 个",  DungeonManager.themeMap.size());
    }
}
