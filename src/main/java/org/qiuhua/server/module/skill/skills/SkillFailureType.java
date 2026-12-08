package org.qiuhua.server.module.skill.skills;

/**
 * 技能组释放失败的原因。
 */
public enum SkillFailureType {
    CONDITION,
    TRIGGER_CONDITION,
    NO_TARGET,
    INSUFFICIENT_MAGIC,
    COOLDOWN,
    GLOBAL_COOLDOWN,
    PLAYER_NOT_READY
}
