package org.qiuhua.server.module.conversation.config;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.conversation.ConversationManager;
import org.qiuhua.server.module.conversation.ConversationTheme;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Map;

public class ConversationFileThemeConfig implements IConfig {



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
        ConversationManager.allConversationDataMap.clear();
        //如果文件夹不在 才生成
        if (!(new File(FileUtils.getDataFolder() , "conversation/theme").exists())){
            FileUtils.saveResource("conversation/theme/示例对话.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("conversation/theme");
        map.forEach((key, value) -> {
            if(ConversationManager.allConversationDataMap.containsKey(key)){
                MSLogger.warn("出现了重名的对话主题 {},本次将越过该配置读取", key);
                return;
            }
            ConversationTheme conversationTheme = new ConversationTheme(value);
            ConversationManager.allConversationDataMap.put(key, conversationTheme);
        });
        MSLogger.info("加载对话 {} 个",  ConversationManager.allConversationDataMap.size());
    }
}
