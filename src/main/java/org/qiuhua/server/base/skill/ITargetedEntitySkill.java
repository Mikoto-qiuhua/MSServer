package org.qiuhua.server.base.skill;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.module.skill.skills.SkillExecution;

public interface ITargetedEntitySkill {

    /**
     * 对实体释放
     * @param skillExecution
     * @param entity
     */
    void castAtEntity(SkillExecution skillExecution, Entity entity);
}
