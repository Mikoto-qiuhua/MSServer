package org.qiuhua.server.base.skill.condition;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 面向坐标目标的技能条件。
 */
public interface IPosCondition extends ICondition {

    /**
     * 判断坐标目标是否满足条件。
     *
     * @param position 当前被检查的坐标
     * @param metadata 技能执行上下文
     * @return 坐标满足条件时为 true
     */
    boolean check(Pos position, SkillMetadata metadata);
}
