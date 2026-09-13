package org.qiuhua.server.module.dungeon.template;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Arrays;
import java.util.regex.Pattern;

public enum DungeonScriptType {
    DUNGEON_LOAD("DungeonLoad"),
    DUNGEON_START("DungeonStart"),
    DUNGEON_FINISH("DungeonFinish"),
    REGION_ENTER("RegionEnter"),
    REGION_LEAVE("RegionLeave"),
    ENTITY_DEATH("EntityDeath");

    private final String name;

    DungeonScriptType(@NotNull String name){
        this.name = name;
    }


    @Nullable
    public static DungeonScriptType parse(String name){
        if(name == null) return null;
        for(DungeonScriptType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的脚本类型 {}", name);
        return null;
    }

    /**
     * 创建匹配全部已注册地牢脚本注解的正则表达式。
     *
     * @return 可提取注解名称和可选区域 ID 的注解行匹配规则
     */
    @NotNull
    public static Pattern createAnnotationPattern(){
        String annotationNames = Arrays.stream(values())
                .map(type -> Pattern.quote(type.name))
                .reduce((left, right) -> left + "|" + right)
                .orElseThrow();
        return Pattern.compile("^\\s*//\\s*@(" + annotationNames + ")(?:\\(\"([^\"]+)\"\\))?\\s*$");
    }

}
