package org.qiuhua.server.module.skill.mechanics;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.skill.skills.SkillExecution;

public class LookMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {


    /**
     * 当整个技能被取消时调用
     * 机制可以在此清理资源
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {

    }

    /**
     * 对实体释放
     *
     * @param skillExecution
     * @param entity
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        skillExecution.getMetadata().getCaster().lookAt(entity);
    }

    /**
     * 对目标释放
     *
     * @param skillExecution
     * @param pos
     */
    @Override
    public void castAtLocation(SkillExecution skillExecution, Pos pos) {
        skillExecution.getMetadata().getCaster().lookAt(pos);
    }
}