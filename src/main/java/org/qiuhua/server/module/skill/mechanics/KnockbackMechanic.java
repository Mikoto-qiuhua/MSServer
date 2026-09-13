package org.qiuhua.server.module.skill.mechanics;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.attribute.Attribute;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 将实体目标沿远离施法者的方向击退。
 */
public class KnockbackMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill {

    /**
     * 击退的水平速度；负数按其绝对值处理。
     */
    @ConfigField(value = "velocity", defaultValue = "1")
    private String velocity = "1";

    /**
     * 击退的 Y 轴速度；正数向上，负数向下。
     */
    @ConfigField(value = "velocityY", defaultValue = "0")
    private String velocityY = "0";

    /**
     * 是否以技能释放原点而非施法者当前位置作为击退基准。
     */
    @ConfigField(value = "fo", defaultValue = "false")
    private boolean fromOrigin;

    private PlaceholderDouble velocityPlaceholder;
    private PlaceholderDouble velocityYPlaceholder;

    /**
     * 初始化击退参数。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        velocityPlaceholder = PlaceholderManager.doubleValue(velocity, 1.0);
        velocityYPlaceholder = PlaceholderManager.doubleValue(velocityY, 0.0);
    }

    /**
     * 技能取消时无需额外清理资源。
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {
    }

    /**
     * 将目标沿远离施法者位置或技能释放原点的方向击退。
     *
     * @param execution 技能执行实例
     * @param entity 击退目标实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        Pos knockbackOrigin = fromOrigin && execution.getMetadata().getOriginPos() != null
                ? execution.getMetadata().getOriginPos()
                : execution.getMetadata().getCaster().getPosition();
        Vec direction = entity.getPosition().sub(knockbackOrigin).asVec();
        double resistanceMultiplier = getResistanceMultiplier(entity);
        double horizontalVelocity = Math.abs(velocityPlaceholder.get(execution.getMetadata(), entity)) * 10.0 * resistanceMultiplier;
        double verticalVelocity = velocityYPlaceholder.get(execution.getMetadata(), entity) * 10.0 * resistanceMultiplier;
        Vec horizontalDirection = new Vec(direction.x(), 0.0, direction.z());
        if (horizontalDirection.length() == 0.0) {
            entity.setVelocity(new Vec(0.0, verticalVelocity, 0.0));
            return;
        }

        entity.setVelocity(horizontalDirection.normalize().mul(horizontalVelocity).withY(verticalVelocity));
    }

    private double getResistanceMultiplier(Entity entity) {
        if (entity instanceof LivingEntity livingEntity) {
            return Math.max(0.0, 1.0 - livingEntity.getAttributeValue(Attribute.KNOCKBACK_RESISTANCE));
        }
        return 1.0;
    }
}
