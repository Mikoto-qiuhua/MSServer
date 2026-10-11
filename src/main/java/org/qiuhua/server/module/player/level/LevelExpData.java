package org.qiuhua.server.module.player.level;

import lombok.Getter;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.util.Map;

public class LevelExpData {


    /**
     * 这个等级数据的等级
     */
    @Getter
    private final Integer level;

    /**
     * 每级需要的经验
     */
    @Getter
    private final Integer exp;

    /**
     * js条件
     */
    private final String condition;

    /**
     * 升级触发的js
     */
    private final String action;


    public LevelExpData(ConfigurationSection config, Integer level){
        this.level = level;
        this.exp = config.getInt("exp", 10);
        this.condition = config.getString("condition", "");
        this.action = config.getString("action", "");
        if(exp <= 0) throw new IllegalArgumentException("等级 " + level + " 的经验必须大于 0");
        //进行js条件预编译
        JavaScript.precompile(condition);
        JavaScript.precompile(action);
    }


    /**
     * 检查升级条件是否满足
     * @param rpgPlayer
     * @return
     */
    public Boolean checkCondition(RPGPlayer rpgPlayer) {
        if(condition.isEmpty()) return true;
        Boolean result = JavaScript.executeInline(condition, Map.of("player", rpgPlayer), Value::asBoolean);
        return result != null && result;
    }

    /**
     * 执行升级动作
     * @param rpgPlayer
     */
    public void runActions(RPGPlayer rpgPlayer){
        JavaScript.executeInline(action, Map.of("player", rpgPlayer), value -> null);
    }

}
