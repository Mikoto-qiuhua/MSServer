package org.qiuhua.server.module.skill.selector.entity;

import java.util.ArrayList;
import java.util.List;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 选择施法者所在世界指定类别目标的选择器。
 */
public class EntitiesInWorldSelector extends AbstractTargetTypeSelector implements IEntitySelector {

    /**
     * 预解析目标类别配置。
     */
    @Override
    public void init() {
        initTargetTypeSelector();
    }

    /**
     * 选择当前实例中未移除且符合目标类别的实体。
     *
     * @param metadata 技能元数据
     * @return 当前世界目标列表
     */
    @Override
    public List<Entity> selectEntities(SkillMetadata metadata) {
        Entity caster = metadata.getCaster();
        if (caster.getInstance() == null) {
            return List.of();
        }
        List<Entity> result = new ArrayList<>();
        for (Entity entity : caster.getInstance().getEntities()) {
            if (isEntityEligible(caster, entity)) {
                result.add(entity);
            }
        }
        return result;
    }
}
