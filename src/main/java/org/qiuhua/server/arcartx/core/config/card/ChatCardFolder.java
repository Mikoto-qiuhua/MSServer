package org.qiuhua.server.arcartx.core.config.card;

import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ChatCardFolder implements IConfig {

    public static final Map<String, ChatCard> chatCardData = new HashMap<>();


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
        chatCardData.clear();
        if (!(new File(FileUtils.getDataFolder() , "arcartx/chat_card").exists())){
            FileUtils.saveResource("arcartx/chat_card/聊天卡片示例.yml", false);
        }
        Map<String, YamlConfiguration> map = FileUtils.loadFiles("arcartx/chat_card");
        map.forEach((key, config) -> {
            ChatCard card = new ChatCard(key, config);
            chatCardData.put(key, card);
        });
        MSLogger.info("加载 {} 个聊天卡片模板", chatCardData.size());
    }


    public static void register(String cardId, ChatCard chatCard) {
        chatCardData.put(cardId, chatCard);

    }



}
