package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.base.skill.condition.IPosCondition;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 判断当前目标是否位于施法者水平视野扇形内的条件。
 * <p>
 * 条件使用施法者位置作为计算起点，施法者的 {@link Pos#yaw()} 作为水平朝向，
 * 目标位置与起点的连线和朝向之间的夹角只在 XZ 平面计算，因此目标的垂直高度不会影响结果。
 * </p>
 */
public class WithinViewAngleCondition implements IEntityCondition, IPosCondition {

    /**
     * 施法者水平视野半角，单位为度；例如 {@code 45} 表示朝向左右各 45 度，支持占位符和数值表达式。
     */
    @ConfigField(value = "angle", defaultValue = "45.0")
    @Getter @Setter
    private String angle = "45.0";

    private PlaceholderDouble anglePlaceholder;

    /**
     * 预编译视野半角配置。
     */
    @Override
    public void init() {
        anglePlaceholder = PlaceholderManager.doubleValue(angle, 45.0);
    }

    /**
     * 判断目标是否位于施法者指定的水平视野半角内。
     * <p>
     * 条件读取施法者与目标的实体位置，必须在相关 Minestom tick 线程调用；不同实例、无实例、
     * 已移除实体或无效角度均判定为不满足。目标与施法者水平零距离时视为位于视野中心。
     * </p>
     *
     * @param entity 当前技能条件上下文中的目标实体
     * @param metadata 技能元数据，用于获取施法者和解析角度表达式
     * @return 目标位于水平视野扇形内时为 true
     */
    @Override
    public boolean check(Entity entity, SkillMetadata metadata) {
        if (entity == null || metadata == null || metadata.getCaster() == null) return false;
        Entity caster = metadata.getCaster();
        if (entity.isRemoved() || caster.isRemoved() || entity.getInstance() == null
                || caster.getInstance() == null || entity.getInstance() != caster.getInstance()) return false;
        return check(entity.getPosition(), metadata, entity);
    }

    /**
     * 判断坐标目标是否位于施法者指定的水平视野半角内。
     * <p>
     * 坐标不带实例归属，因此仅验证施法者当前实例与状态；调用者必须保证坐标属于该实例。
     * </p>
     *
     * @param position 当前技能条件上下文中的目标坐标
     * @param metadata 技能元数据，用于获取施法者和解析角度表达式
     * @return 目标坐标位于水平视野扇形内时为 true
     */
    @Override
    public boolean check(Pos position, SkillMetadata metadata) {
        if (position == null || metadata == null || metadata.getCaster() == null) return false;
        Entity caster = metadata.getCaster();
        if (caster.isRemoved() || caster.getInstance() == null) return false;
        return check(position, metadata, null);
    }

    private boolean check(Pos targetPosition, SkillMetadata metadata, Entity targetEntity) {
        Entity caster = metadata.getCaster();
        double halfAngle = anglePlaceholder.get(metadata, targetEntity);
        if (!Double.isFinite(halfAngle) || halfAngle < 0.0 || halfAngle > 180.0) return false;

        Pos casterPosition = caster.getPosition();
        double x = targetPosition.x() - casterPosition.x();
        double z = targetPosition.z() - casterPosition.z();
        double horizontalDistanceSquared = x * x + z * z;
        if (horizontalDistanceSquared == 0.0 || halfAngle >= 180.0) return true;

        double yawRadians = Math.toRadians(casterPosition.yaw());
        double forwardX = -Math.sin(yawRadians);
        double forwardZ = Math.cos(yawRadians);
        double cosine = (forwardX * x + forwardZ * z) / Math.sqrt(horizontalDistanceSquared);
        return cosine >= Math.cos(Math.toRadians(halfAngle));
    }
}
