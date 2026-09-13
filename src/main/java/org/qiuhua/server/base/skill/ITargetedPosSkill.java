package org.qiuhua.server.base.skill;

import net.minestom.server.coordinate.Pos;
import org.qiuhua.server.module.skill.skills.SkillExecution;

public interface ITargetedPosSkill {

    /**
     * 对目标释放
     * @param skillExecution
     * @param pos
     */
    void castAtLocation(SkillExecution skillExecution, Pos pos);
}
