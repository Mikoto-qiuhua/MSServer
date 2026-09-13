package org.qiuhua.server.module.conversation;

import lombok.Getter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.*;

public class ConversationNode {

    /**
     * 对话内容
     */
    @Getter
    private final List<String> message = new ArrayList<>();

    /**
     * 可以回复的列表
     */
    @Getter
    private final List<ConversationReply> replyList = new ArrayList<>();


    public ConversationNode(ConfigurationSection config){
        message.addAll(config.getStringList("message"));
        List<Map<?, ?>> replyList = config.getMapList("reply");
        replyList.forEach(map -> {
            String condition = (String) map.get("condition");
            String message = (String) map.get("message");
            String node = (String) map.get("node");
            String action = (String) map.get("action");
            ConversationReply conversationReply = new ConversationReply(condition, message, node, action);
            this.replyList.add(conversationReply);
        });
    }

    /**
     * 获取玩家可用的回复列表
     * @param rpgPlayer
     * @return
     */
    public LinkedHashMap<String, ConversationReply> getReplyMap(RPGPlayer rpgPlayer){
        LinkedHashMap<String, ConversationReply> replyMap = new LinkedHashMap<>();
        this.replyList.forEach(conversationReply -> {
            if(conversationReply.checkCondition(rpgPlayer)){
                replyMap.put(UUID.randomUUID().toString(), conversationReply);
            }
        });
        return replyMap;
    }

}
