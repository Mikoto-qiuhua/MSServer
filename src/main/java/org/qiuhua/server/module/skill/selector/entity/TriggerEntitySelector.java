package org.qiuhua.server.module.skill.selector.entity;

import java.util.List;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择技能触发者的实体选择器。
 */
public class TriggerEntitySelector implements IEntitySelector {

    /**
     * 选择触发者实体。
     *
     * @param metadata 技能元数据
     * @return 触发者不存在时返回空列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        Entity trigger = metadata.getTrigger();
        return trigger == null || !AbstractTargetTypeSelector.isPlayerTargetEligible(trigger)
                ? List.of() : List.of(trigger);
    }
}
