package org.qiuhua.server.base.skill.condition;

import net.minestom.server.entity.Entity;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 面向实体目标的技能条件。
 */
public interface IEntityCondition extends ICondition {

    /**
     * 判断实体目标是否满足条件。
     *
     * @param entity 当前被检查的实体
     * @param metadata 技能执行上下文
     * @return 实体满足条件时为 true
     */
    boolean check(Entity entity, SkillMetadata metadata);
}
