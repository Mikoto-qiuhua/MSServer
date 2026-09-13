package org.qiuhua.server.base.skill.selector;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

import java.util.List;

public interface IEntitySelector extends ISelector {

    /**
     * 选择目标实体
     * @param metadata 技能元数据（包含施法者、触发者等）
     * @return 目标实体列表
     */
    List<Entity> selectEntities(SkillMetadata metadata);
}
