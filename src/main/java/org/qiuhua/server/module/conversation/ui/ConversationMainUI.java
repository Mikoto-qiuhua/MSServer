package org.qiuhua.server.module.conversation.ui;

import net.minestom.server.entity.Player;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.module.conversation.ConversationNode;
import org.qiuhua.server.module.conversation.ConversationReply;
import org.qiuhua.server.module.conversation.ConversationSession;
import org.qiuhua.server.module.conversation.ConversationTheme;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class ConversationMainUI implements IConfig {

    private final String UI_ID = "Conversation:Main";

    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "conversation/ui.yml").exists())){
            FileUtils.saveResource("conversation/ui.yml", false);
        }
        config = FileUtils.loadFile("conversation/ui.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载对话界面UI | ID: {}", UI_ID);
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "conversation/ui.yml").exists())){
            FileUtils.saveResource("conversation/ui.yml", false);
        }
        config = FileUtils.loadFile("conversation/ui.yml");
        registerUi();
    }

    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
        arcartXUI.registerCallBack(CallBackType.CLOSE, callData -> {
            RPGPlayer rpgPlayer = (RPGPlayer) callData.getPlayer();
            //玩家没登入前不能执行
            if(!rpgPlayer.getLoginData().isLoginSuccessful()) return;

            rpgPlayer.setConversationSession(null);
        });


        //回调函数 包处理
        arcartXUI.registerCallBack(CallBackType.PACKET, callData -> {
            //包头
            String identifier = callData.getIdentifier();
            //数据合集
            List<String> data = callData.getData();
            Player player = callData.getPlayer();
            if(data.isEmpty()) return;
            MSLogger.debug("{} 收到包 {} | {}", UI_ID, identifier, data);
            if(player instanceof RPGPlayer rpgPlayer){
                //玩家登入且数据加载完成后才能执行
                if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;

                switch (identifier){
                    case "reply":
                        if(data.size() == 1){
                            conversationReply(rpgPlayer, data.getFirst());
                        }
                        break;
                }
            }
        });
        MSLogger.info("已注册对话界面UI | ID: {}", UI_ID);
    }




    public static void open(RPGPlayer rpgPlayer, ConversationSession conversationSession){
        arcartXUI.open(rpgPlayer, ()->{
            rpgPlayer.setConversationSession(conversationSession);
            sendConversationInfo(rpgPlayer);
        });
    }


    /**
     * 给玩家发送一个对话主题并开始当前的对话节点
     * 数据结构
     * Map
     *      packet 自定义数据包
     *      message 当前的消息 列表类型的字符串
     *      canReply 是否可以回复
     *      replyList 当前可回复的选项列表 每个选项一个map
     *          Map
     *              uuid 索引用的uuid
     *              message 回复选项的内容
     *
     *
     * @param rpgPlayer
     */
    private static void sendConversationInfo(RPGPlayer rpgPlayer){
        ConversationSession conversationSession = rpgPlayer.getConversationSession();
        if(conversationSession == null) return;
        ConversationNode conversationNode = conversationSession.getConversationNode();
        Map<String, Object> conversationInfoMap = new HashMap<>();
        conversationInfoMap.put("message", conversationNode.getMessage());
        LinkedHashMap<String, ConversationReply> replyMap = conversationSession.getReplyMap();
        conversationInfoMap.put("canReply", !replyMap.isEmpty());
        List<Map<String, Object>> replyList = new ArrayList<>();
        replyMap.forEach((key, value) -> {
            Map<String, Object> map = new HashMap<>();
            map.put("uuid", key);
            map.put("message", value.getMessage());
            replyList.add(map);
        });
        conversationInfoMap.put("replyList", replyList);
        conversationInfoMap.put("packet", conversationSession.getConversationTheme().getPacket());
        arcartXUI.sendPacket(rpgPlayer, "ConversationInfoPacket", conversationInfoMap);
    }


    /**
     * 回复一个指定的选项
     * @param rpgPlayer
     * @param replyUUID
     */
    private static void conversationReply(RPGPlayer rpgPlayer, String replyUUID){
        ConversationSession conversationSession = rpgPlayer.getConversationSession();
        if(conversationSession == null) return;
        ConversationTheme conversationTheme = conversationSession.getConversationTheme();
        ConversationReply conversationReply = conversationSession.getReplyMap().get(replyUUID);
        //没有对话主题或者没有这个回复选项 则结束
        if(conversationTheme == null || conversationReply == null ) return;
        //玩家未通过这个回复选项的条件检查 则结束
        if(!conversationReply.checkCondition(rpgPlayer)) return;
        ConversationNode conversationNode = conversationTheme.getNodeMap().get(conversationReply.getNode());
        if(conversationNode != null && conversationSession.updateConversationNode(conversationNode)){
            sendConversationInfo(rpgPlayer);
            return;
        }
        arcartXUI.sendPacket(rpgPlayer, "ConversationStopPacket", Map.of());

    }







}
