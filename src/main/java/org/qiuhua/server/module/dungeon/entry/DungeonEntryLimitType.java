package org.qiuhua.server.module.dungeon.entry;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 地牢主题的进入次数限制类型。
 */
public enum DungeonEntryLimitType {
    NONE("无限制"),
    DAILY("每日限制"),
    WEEKLY("每周限制");

    private final String name;

    DungeonEntryLimitType(@NotNull String name){
        this.name = name;
    }

    @Nullable
    public static DungeonEntryLimitType parse(String name){
        if(name == null) return null;
        for(DungeonEntryLimitType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的地牢限制 {}", name);
        return null;
    }
}
