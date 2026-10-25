package org.qiuhua.server.base.trigger;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.utils.logger.MSLogger;

public enum TriggerType {

    SKILL_CAST_PRE("onSkillCastPre"), // 技能释放前
    SKILL_CAST_POST("onSkillCastPost"), // 技能释放后
    DAMAGE_CALCULATE_START("onDamageCalculateStart"),     // 造成伤害计算开始
    DAMAGE_CALCULATE_END("onDamageCalculateEnd"),   // 造成伤害计算结束
    DAMAGE_TAKEN_START("onDamageTakenStart"), // 受到伤害计算开始
    DAMAGE_TAKEN_END("onDamageTakenEnd"), // 受到伤害计算结束
    ENCHANTMENT_LEVEL_CHANGE("onEnchantmentLevelChange"), // 附魔生效等级变化
    ENTITY_SPAWN("onSpawn"), // 实体生成
    ENTITY_TICK("onTick"), // 实体周期触发
    ENTITY_DEATH("onDeath"), // 实体死亡
    ENTITY_KILL("onKill"); // 实体击杀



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
