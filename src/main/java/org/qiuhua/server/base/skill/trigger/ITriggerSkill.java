package org.qiuhua.server.base.skill.trigger;

import org.qiuhua.server.module.skill.trigger.TriggerSkillData;

import java.util.List;

/**
 * 可持有技能触发器的实体。
 */
public interface ITriggerSkill {

    /**
     * 受伤触发
     */
    List<TriggerSkillData> getON_DAMAGETrigger();

    /**
     * 死亡触发
     */
    List<TriggerSkillData> getON_DEATHTrigger();

    /**
     * 击杀实体触发
     */
    List<TriggerSkillData> getON_KILLTrigger();

    /**
     * 实体生成时触发
     */
    List<TriggerSkillData> getON_SPAWNTrigger();

    /**
     * 每tick触发
     */
    List<TriggerSkillData> getON_TICKTrigger();

    /**
     * 生命值降低时触发
     */
    List<TriggerSkillData> getON_LOW_HEALTHTrigger();

}
