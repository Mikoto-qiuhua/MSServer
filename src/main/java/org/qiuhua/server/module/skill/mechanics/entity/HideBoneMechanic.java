package org.qiuhua.server.module.skill.mechanics.entity;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.arcartx.core.effect.ArcartXEffectManager;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXEntity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 隐藏实体模型的指定骨骼
 */
public class HideBoneMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill {

    /**
     * 骨骼名。
     */
    @ConfigField(value = "bone", defaultValue = "")
    private String bone = "";


    /**
     * 骨骼名。
     */
    @ConfigField(value = "hide", defaultValue = "true")
    private boolean hide = true;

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
        if(entity instanceof IArcartXEntity arcartXEntity){
            arcartXEntity.getArcartXEntity().setHideBone(bone, hide);
        }
    }




}
