package org.qiuhua.server.module.quest.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.quest.QuestManager;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class QuestFileConfig implements IConfig{

    @Override
    public void reload() {
        load();
    }

    @Override
    public void load(){
        QuestManager.questTemplate.clear();
        //如果文件夹不在 才生成
        if (!(new File(FileUtils.getDataFolder() , "quest/quests").exists())){
            FileUtils.saveResource("quest/quests/示例任务.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("quest/quests");
        map.forEach((key, config) -> {
            if(QuestManager.questTemplate.containsKey(key)){
                MSLogger.warn("出现了重名的任务 {} 请注意修改,本次将越过该配置读取", key);
                return;
            }
            try {
                QuestTemplate questTemplate = new QuestTemplate(key, config);
                QuestManager.questTemplate.put(key, questTemplate);
            }catch(RuntimeException exception){
                MSLogger.error("任务 {} 加载失败", exception, key);
            }
        });
        MSLogger.info("加载任务 {} 个", QuestManager.questTemplate.size());
    }


}
