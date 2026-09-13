package org.qiuhua.server.module.dungeon.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.dungeon.template.DungeonTemplate;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.io.File;
import java.util.List;

public class DungeonTemplateFileConfig implements IConfig {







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
        DungeonManager.templateMap.clear();
        if(!(new File(FileUtils.getDataFolder() , "dungeon/templates").exists())){
            FileUtils.saveResource("dungeon/templates/示例地牢模版/settings.yml", false);
        }
        List<String> subFilesName = FileUtils.loadSubFilesName("dungeon/templates");
        subFilesName.forEach(subFileName -> {
            if(!(new File(FileUtils.getDataFolder() , "dungeon/templates/" + subFileName + "/settings.yml").exists())){
                MSLogger.warn("地牢模版 {} 未拥有settings.yml配置 跳过加载", subFileName);
                return;
            }
            DungeonTemplate dungeonTemplate = new DungeonTemplate(subFileName);
            DungeonManager.templateMap.put(subFileName, dungeonTemplate);
        });
        MSLogger.info("加载地牢模版 {} 个",  DungeonManager.templateMap.size());
    }
}
