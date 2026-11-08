package org.qiuhua.server.module.skill.selector.entity;

import java.util.List;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择智能施法者当前攻击目标的选择器。
 */
public class SelfTargetEntitySelector implements IEntitySelector {

    /**
     * 选择智能实体当前未移除的攻击目标。
     *
     * @param metadata 技能元数据
     * @return 当前攻击目标列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        if (metadata.getCaster() instanceof AbstractAiEntity aiEntity
                && aiEntity.getTarget() != null && !aiEntity.getTarget().isRemoved()
                && AbstractTargetTypeSelector.isPlayerTargetEligible(aiEntity.getTarget())) {
            return List.of(aiEntity.getTarget());
        }
        return List.of();
    }
}
