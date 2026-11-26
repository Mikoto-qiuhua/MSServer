package org.qiuhua.server.module.monster;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.dungeon.theme.DungeonThemeType;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.*;

public enum MonsterType {
    TRAINING_DUMMY("训练假人"),
    NPC("NPC"),
    DEFAULT("默认怪物"),
    GATHERABLE("采集物");

    private final String name;

    MonsterType(@NotNull String name){
        this.name = name;
    }


    @Nullable
    public static MonsterType parse(String name){
        if(name == null) return null;
        for(MonsterType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的怪物类型 {}", name);
        return null;
    }


}