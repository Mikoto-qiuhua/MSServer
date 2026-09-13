package org.qiuhua.server.module.dungeon.theme;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 地牢主题的玩法类型。
 */
public enum DungeonThemeType {
    NORMAL("常规");
//    ABYSS("深渊"),
//    ROGUELIKE("肉鸽");

    private final String name;

    DungeonThemeType(@NotNull String name){
        this.name = name;
    }

    /**
     * 按配置中的中文名称或枚举名称解析主题类型。
     *
     * @param name 配置声明的主题类型
     * @return 匹配的主题类型
     */
    @Nullable
    public static DungeonThemeType parse(String name){
        if(name == null) return null;
        for(DungeonThemeType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的地牢主题 {}", name);
        return null;
    }
}
