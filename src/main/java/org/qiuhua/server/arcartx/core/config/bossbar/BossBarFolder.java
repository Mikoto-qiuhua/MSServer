package org.qiuhua.server.arcartx.core.config.bossbar;


import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class BossBarFolder implements IConfig {


    public static final Map<String, BossBar> bossBarData = new HashMap<>();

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
        bossBarData.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/boss_bar").exists())){
            FileUtils.saveResource("arcartx/boss_bar/boss血条示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/boss_bar");
        map.forEach((key, config) -> {
            BossBar bossBar = new BossBar(key, config);
            bossBarData.put(key, bossBar);
        });
        MSLogger.info("加载 {} 个BossBar", bossBarData.size());
    }
}
