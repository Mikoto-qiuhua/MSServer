package org.qiuhua.server.module.conversation;

import lombok.Getter;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.*;

public class ConversationTheme {

    /**
     * 自定义数据包
     */
    @Getter
    private final Map<String, Object> packet = new HashMap<>();

    /**
     * 开始条件
     */
    @Getter
    private final LinkedHashMap<String, String> startConditionMap = new LinkedHashMap<>();

    /**
     * 对话节点
     */
    @Getter
    private final Map<String, ConversationNode> nodeMap = new HashMap<>();

    public ConversationTheme(YamlConfiguration config){
        ConfigurationSection packetSection = config.getConfigurationSection("Packet");
        if(packetSection != null){
            for (String key : packetSection.getKeys(false)) {
                packet.put(key, packetSection.get(key));
            }
        }
        List<Map<?, ?>> startCondition = config.getMapList("Start");
        startCondition.forEach(map -> {
            String condition = (String) map.get("condition");
            String node = (String) map.get("node");
            if(node == null || node.isEmpty()) return;
            if(condition == null){
                condition = "";
            }else {
                JavaScript.precompile(condition);
            }
            startConditionMap.put(condition, node);
        });

        ConfigurationSection nodeSection = config.getConfigurationSection("Node");
        if(nodeSection != null){
            for (String key : nodeSection.getKeys(false)){
                ConversationNode conversationNode = new ConversationNode(nodeSection.getConfigurationSection(key));
                nodeMap.put(key, conversationNode);
            }
        }

    }


    /**
     * 获取玩家这个对话主题的开始节点
     * @param rpgPlayer
     * @return
     */
    @Nullable
    public ConversationNode getStartNode(RPGPlayer rpgPlayer){
        for (String key : startConditionMap.keySet()){
            String nodeId = startConditionMap.get(key);
            Boolean value = JavaScript.executeInline(key, Map.of("player", rpgPlayer), Value::asBoolean);
            if(nodeMap.containsKey(nodeId) && (value == null || value)){
                return nodeMap.get(nodeId);
            }
        }
        return null;
    }



}
