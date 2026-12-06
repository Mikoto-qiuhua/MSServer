package org.qiuhua.server.module.conversation;

import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.conversation.command.ConversationCommand;
import org.qiuhua.server.module.conversation.config.ConversationFileThemeConfig;
import org.qiuhua.server.module.conversation.ui.ConversationMainUI;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.HashMap;
import java.util.Map;

public class ConversationManager {

    /**
     * 存储了全部的对话数据
     */
    public static final Map<String, ConversationTheme> allConversationDataMap = new HashMap<>();





    public static void init(){
        ConfigManager.loadConfig("conversation", "conversations", new ConversationFileThemeConfig());
        ConfigManager.loadConfig("conversation", "ui", new ConversationMainUI());
        new ConversationCommand();
    }


    /**
     * 给玩家打开一个指定的对话主题
     * @param rpgPlayer
     * @param themeId
     */
    public static void openConversationTheme(RPGPlayer rpgPlayer, String themeId){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;

        ConversationTheme conversationTheme = allConversationDataMap.get(themeId);
        if(conversationTheme == null) return;
        ConversationNode startNode = conversationTheme.getStartNode(rpgPlayer);
        if(startNode != null){
            ConversationMainUI.open(rpgPlayer, new ConversationSession(rpgPlayer, conversationTheme, startNode));
        }
    }




}
