package org.qiuhua.server.utils.script;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

public enum ScriptType {

    /**
     * 地牢加载事件 参数: 地牢对象
     */
    DUNGEON_LOAD("DungeonLoad"),

    /**
     * 地牢开始事件 参数: 地牢对象
     */
    DUNGEON_START("DungeonStart"),
    /**
     * 地牢结束事件 参数: 地牢对象
     */
    DUNGEON_FINISH("DungeonFinish"),
    /**
     * 进入区域事件 参数: 玩家对象、区域id、世界实例
     */
    REGION_ENTER("RegionEnter"),
    /**
     * 离开区域事件 参数: 玩家对象、区域id、世界实例
     */
    REGION_LEAVE("RegionLeave"),

    /**
     * 怪物死亡事件 参数: 事件对象、击杀者、死亡者、怪物id
     */
    MONSTER_DEATH("MonsterDeath");

    private final String name;

    ScriptType(@NotNull String name){
        this.name = name;
    }

    @Nullable
    public static ScriptType parse(String name){
        if(name == null) return null;
        for(ScriptType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的脚本类型 {}", name);
        return null;
    }

}
