package org.qiuhua.server.module.skill.condition;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.condition.IEntityCondition;
import org.qiuhua.server.base.skill.condition.IPosCondition;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

/**
 * 判断目标与施法者之间的三维距离是否满足条件。
 */
public class DistanceCondition implements IEntityCondition, IPosCondition {

    /**
     * 目标距离比较或闭区间表达式，单位为方块，支持占位符；未写比较符时默认要求距离小于等于该值。
     */
    @ConfigField(value = "d", defaultValue = "<=5.0")
    @Getter @Setter
    private String distance = "<=5.0";

    private NumericConditionValue distanceValue;

    /**
     * 预编译距离比较配置。
     */
    @Override
    public void init() {
        distanceValue = NumericConditionValue.parse(distance, "=");
    }

    /**
     * 判断实体目标与施法者之间的三维距离是否满足距离表达式。
     * <p>
     * 此方法读取实体位置和实例状态，必须由技能框架所在的 Minestom tick 线程调用。
     * </p>
     *
     * @param entity 当前技能条件上下文中的目标实体
     * @param metadata 技能元数据，用于获取施法者并解析距离表达式
     * @return 实体目标距离满足表达式时为 true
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
     * 判断坐标目标与施法者之间的三维距离是否满足距离表达式。
     * <p>
     * 坐标不带实例归属，因此调用方必须保证坐标属于施法者当前实例。
     * </p>
     *
     * @param position 当前技能条件上下文中的目标坐标
     * @param metadata 技能元数据，用于获取施法者并解析距离表达式
     * @return 坐标目标距离满足表达式时为 true
     */
    @Override
    public boolean check(Pos position, SkillMetadata metadata) {
        if (position == null || metadata == null || metadata.getCaster() == null) return false;
        Entity caster = metadata.getCaster();
        if (caster.isRemoved() || caster.getInstance() == null) return false;
        return check(position, metadata, null);
    }

    private boolean check(Pos targetPosition, SkillMetadata metadata, Entity targetEntity) {
        Pos casterPosition = metadata.getCaster().getPosition();
        double x = targetPosition.x() - casterPosition.x();
        double y = targetPosition.y() - casterPosition.y();
        double z = targetPosition.z() - casterPosition.z();
        double distanceSquared = x * x + y * y + z * z;
        if (!Double.isFinite(distanceSquared)) return false;
        return distanceValue != null && distanceValue.matches(casterPosition.distance(targetPosition), metadata, targetEntity);
    }
}
