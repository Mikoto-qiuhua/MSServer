package org.qiuhua.server.base.loot;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

public enum LootType {
    ITEM("物品"),
    EXP("经验"),
    ECONOMY("经济"),
    EMPTY("空");


    private final String name;

    LootType(@NotNull String name){
        this.name = name;
    }

    @Nullable
    public static LootType parse(String name){
        if(name == null) return null;
        for(LootType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的战利品类型 {}", name);
        return null;
    }

}
