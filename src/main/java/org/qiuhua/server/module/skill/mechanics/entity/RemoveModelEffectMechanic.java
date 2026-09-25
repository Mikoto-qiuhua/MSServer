package org.qiuhua.server.module.skill.mechanics.entity;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.arcartx.core.effect.ArcartXEffectManager;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 在实体或坐标目标位置播放带唯一标识的 ArcartX 模型特效。
 */
public class RemoveModelEffectMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {

    /**
     * 特效唯一标识，用于客户端后续移除该特效。
     */
    @ConfigField(value = "identifier", defaultValue = "")
    private String identifier = "";


    /**
     * 模型特效不持有需要取消的服务端资源。
     *
     * @param execution 被取消的技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 将模型特效绑定到实体目标，并发送给该实体的观察者。
     *
     * @param execution 当前技能执行实例
     * @param entity    实体目标
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        ArcartXEffectManager.removeModelEffect(entity, identifier);
    }

    /**
     * 在坐标目标位置播放模型特效，并发送给同一实例内附近的玩家。
     *
     * @param execution 当前技能执行实例
     * @param position  坐标目标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        Entity caster = execution.getMetadata().getCaster();
        ArcartXEffectManager.removeModelEffect(caster.getInstance(), identifier, caster.getPosition());
    }



}
