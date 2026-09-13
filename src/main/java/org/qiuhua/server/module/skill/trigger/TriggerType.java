package org.qiuhua.server.module.skill.trigger;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.monster.MonsterType;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 技能触发器类型。
 */
public enum TriggerType {

    /**
     * 受到伤害时触发
     * 上下文：caster=受伤者, trigger=攻击者, target=攻击者
     */
    ON_DAMAGE("onDamage"),

    /**
     * 实体死亡时触发
     * 上下文：caster=死亡者, trigger=击杀者, target=击杀者
     */
    ON_DEATH("onDeath"),

    /**
     * 击杀目标时触发
     * 上下文：caster=击杀者, trigger=死亡者, target=死亡者
     */
    ON_KILL("onKill"),

    /**
     * 实体生成时触发
     * 上下文：caster=自身, trigger=自身, target=null
     */
    ON_SPAWN("onSpawn"),

    /**
     * 每 N tick 触发（周期性）
     * 上下文：caster=自身, trigger=自身, target=null
     */
    ON_TICK("onTick");

    private final String name;

    TriggerType(@NotNull String name){
        this.name = name;
    }


    @Nullable
    public static TriggerType parse(String name){
        if(name == null) return null;
        for(TriggerType type : values()){
            if(type.name.equals(name) || type.name().equalsIgnoreCase(name)) return type;
        }
        MSLogger.warn("未知的触发器类型 {}", name);
        return null;
    }
}