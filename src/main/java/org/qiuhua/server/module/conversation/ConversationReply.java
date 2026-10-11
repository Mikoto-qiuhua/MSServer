package org.qiuhua.server.module.conversation;

import org.graalvm.polyglot.Value;
import lombok.Getter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.Map;

public class ConversationReply {

    /**
     * 条件
     */
    private final String condition;

    /**
     * 回复的内容
     */
    @Getter
    private final String message;

    /**
     * 跳转的节点
     */
    @Getter
    private final String node;

    /**
     * js动作
     */
    private final String action;


    public ConversationReply(String condition, String message, String node, String action){
        this.condition = condition;
        this.message = message;
        this.node = node;
        this.action = action;
    }


    /**
     * 检查是否满足回复的条件
     * @param rpgPlayer
     * @return
     */
    public boolean checkCondition(RPGPlayer rpgPlayer){
        Boolean value = JavaScript.executeInline(condition, Map.of("player", rpgPlayer), Value::asBoolean);
        return value == null || value;
    }

    /**
     * 执行动作
     * @param rpgPlayer
     */
    public void runAction(RPGPlayer rpgPlayer){
        JavaScript.executeInline(action, Map.of("player", rpgPlayer), value -> null);
    }



}
