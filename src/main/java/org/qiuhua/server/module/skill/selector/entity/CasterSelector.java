package org.qiuhua.server.module.skill.selector.entity;

import java.util.List;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择施法者自身的实体选择器。
 */
public class CasterSelector implements IEntitySelector {

    /**
     * 选择施法者实体。
     *
     * @param metadata 技能元数据
     * @return 仅包含施法者的列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        Entity caster = metadata.getCaster();
        return AbstractTargetTypeSelector.isPlayerTargetEligible(caster) ? List.of(caster) : List.of();
    }
}
