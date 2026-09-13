package org.qiuhua.server.base.skill;

import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 单个技能机制接口 - 可组合的原子技能单元
 * 例如：伤害机制、粒子机制、音效机制、延迟机制等
 *
 * 每个机制都可以有自己的延迟时间，延迟结束后才会执行
 */
public interface ISkillMechanic  {


    /**
     * 执行技能
     * @param execution
     */
    void execute(SkillExecution execution);


    /**
     * 当整个技能被取消时调用
     * 机制可以在此清理资源
     *
     * @param execution 技能执行实例
     */
    void onCancelled(SkillExecution execution);




}