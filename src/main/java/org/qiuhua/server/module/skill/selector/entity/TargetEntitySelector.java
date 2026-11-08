package org.qiuhua.server.module.skill.selector.entity;

import java.util.ArrayList;
import java.util.List;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择技能上下文实体目标的选择器。
 */
public class TargetEntitySelector implements IEntitySelector {

    /**
     * 复制当前实体目标。
     *
     * @param metadata 技能元数据
     * @return 实体目标列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        return metadata.getTargets().stream()
                .filter(AbstractTargetTypeSelector::isPlayerTargetEligible)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }
}
