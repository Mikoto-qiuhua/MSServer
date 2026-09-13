package org.qiuhua.server.module.skill.mechanics.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.IEntitySelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 播放 ArcartX 实体动画的机制。
 */
public class AnimationMechanic extends AbstractSkillMechanic<IEntitySelector> implements ITargetedEntitySkill {

    /**
     * 动画名称。
     */
    @ConfigField(value = "anim", defaultValue = "")
    @Getter @Setter @Accessors(chain = true)
    private String animation = "";

    /**
     * 动画的播放速度。
     */
    @ConfigField(value = "spd", defaultValue = "1")
    @Getter @Setter @Accessors(chain = true)
    private String speed = "1";

    /**
     * 切换到这个动画的过渡时间（tick）。
     */
    @ConfigField(value = "trans", defaultValue = "5")
    @Getter @Setter @Accessors(chain = true)
    private int transitionTime = 5;

    /**
     * 动画的持续时间（tick），-1 为播放完整动画。
     */
    @ConfigField(value = "keep", defaultValue = "-1")
    @Getter @Setter @Accessors(chain = true)
    private long keepTime = -1;

    private PlaceholderDouble speedPlaceholder;


    @Override
    public void init(SkillConfig config) {
        super.init(config);
        speedPlaceholder = PlaceholderManager.doubleValue(speed, 1.0);
    }

    /**
     * 当整个技能被取消时调用。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 对实体播放动画。
     *
     * @param skillExecution 技能执行实例
     * @param entity 实体目标
     */
    @Override
    public void castAtEntity(SkillExecution skillExecution, Entity entity) {
        if (entity instanceof IArcartXEntity arcartXEntity) {
            double speedValue = speedPlaceholder.get(skillExecution.getMetadata(), entity);
            arcartXEntity.getArcartXEntity().playAnimation(animation, speedValue, transitionTime, keepTime);
        }
    }
}
