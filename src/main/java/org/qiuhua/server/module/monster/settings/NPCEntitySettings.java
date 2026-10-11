package org.qiuhua.server.module.monster.settings;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.monster.entity.NPCEntity;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.Map;

public class NPCEntitySettings implements IMonsterSettings {


    /**
     * 交互间隔
     */
    @ConfigField(defaultValue = "1000")
    @Getter @Setter
    private int interactInterval;

    /**
     *  右键交互触发的动作
     *  player 是玩家
     *  entity 是npc本身
     */
    @ConfigField(defaultValue = "")
    @Getter @Setter
    private String interactionAction;

    /**
     *  可见条件的脚本
     *  player 是玩家
     *  entity 是npc本身
     */
    @ConfigField(defaultValue = "")
    @Getter @Setter
    private String viewableCondition;


    @Override
    public NPCEntitySettings clone() {
        try {
            return  (NPCEntitySettings) super.clone();
        } catch (CloneNotSupportedException e) {
            MSLogger.error("克隆 NPCEntitySettings 配置对象失败", e);
        }
        return new NPCEntitySettings();
    }


    /**
     * 检查可视条件
     * @param rpgPlayer
     * @param npcEntity
     * @return
     */
    public boolean checkViewableCondition(RPGPlayer rpgPlayer, NPCEntity npcEntity){
        Boolean value = JavaScript.executeInline(viewableCondition, Map.of("player", rpgPlayer, "entity", npcEntity), Value::asBoolean);
        return value == null || value;
    }

    /**
     * 执行交互动作
     * @param rpgPlayer
     * @param npcEntity
     */
    public void runInteractionAction(RPGPlayer rpgPlayer, NPCEntity npcEntity){
        JavaScript.executeInline(interactionAction, Map.of("player", rpgPlayer, "entity", npcEntity), value -> null);
    }
}
