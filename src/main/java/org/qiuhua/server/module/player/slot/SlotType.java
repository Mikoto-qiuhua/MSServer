package org.qiuhua.server.module.player.slot;


import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

public enum SlotType {

    /**
     * 主武器
     */
    MAIN("主手"),

    /**
     * 副手武器
     */
    SECONDARY("副手"),

    /**
     * 装备槽位
     */
    EQUIP("装备"),

    /**
     * 技能槽位
     */
    SKILL("技能");

    private final String name;

    SlotType(@NotNull String name){
        this.name = name;
    }

    /**
     * 按配置中的中文名称或枚举名称解析主题类型。
     *
     * @param name 配置声明的主题类型
     * @return 匹配的主题类型
     */
    @Nullable
    public static SlotType parse(String name){
        if(name == null) return null;
        for(SlotType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的装备槽位类型 {}", name);
        return null;
    }

}
