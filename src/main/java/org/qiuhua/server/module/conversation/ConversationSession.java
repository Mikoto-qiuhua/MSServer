package org.qiuhua.server.module.conversation;

import lombok.Getter;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.LinkedHashMap;

public class ConversationSession {


    /**
     * 当前会话的主题
     */
    @Getter
    private final ConversationTheme conversationTheme;

    /**
     * 当前会话的节点
     */
    @Getter
    private ConversationNode conversationNode;

    /**
     * 玩家可以回复的对话
     */
    @Getter
    private LinkedHashMap<String, ConversationReply> replyMap = new LinkedHashMap<>();

    @Getter
    private final RPGPlayer rpgPlayer;


    public ConversationSession(RPGPlayer rpgPlayer, ConversationTheme conversationTheme, ConversationNode conversationNode){
        this.rpgPlayer = rpgPlayer;
        this.conversationTheme = conversationTheme;
        this.conversationNode = conversationNode;
        replyMap.putAll(conversationNode.getReplyMap(rpgPlayer));
    }


    /**
     * 跟新当前的对话节点
     * @param conversationNode
     * @return
     */
    public boolean updateConversationNode(ConversationNode conversationNode){
        if(conversationNode == this.conversationNode) return false;
        this.conversationNode = conversationNode;
        replyMap.clear();
        replyMap.putAll(conversationNode.getReplyMap(rpgPlayer));
        return true;
    }




}
