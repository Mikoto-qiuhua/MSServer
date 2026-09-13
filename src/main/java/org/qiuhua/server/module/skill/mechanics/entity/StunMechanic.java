package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderBoolean;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

public class StunMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {


    /**
     * 是否眩晕
     */
    @ConfigField(value = "state", defaultValue = "true")
    @Getter @Setter
    private String stun;

    private PlaceholderBoolean stunPlaceholder;

    /**
     * 加载机制持有的技能组。
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        stunPlaceholder = PlaceholderManager.booleanValue(stun, true);
    }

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
        if(entity instanceof AbstractAiEntity aiEntity){
            aiEntity.setStun(stunPlaceholder.get(skillExecution.getMetadata(), entity));
        }
    }
}
