package org.qiuhua.server.module.skill.mechanics;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.base.skill.ITargetedEntitySkill;
import org.qiuhua.server.base.skill.ITargetedPosSkill;
import org.qiuhua.server.base.skill.selector.ISelector;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 使施法者朝目标方向冲刺。
 */
public class LungeMechanic extends AbstractSkillMechanic<ISelector> implements ITargetedEntitySkill, ITargetedPosSkill {

    /**
     * 冲刺的水平速度；负数按其绝对值处理，最终速度向量长度最大为 4。
     */
    @ConfigField(value = "velocity", defaultValue = "1")
    private String velocity = "1";

    /**
     * 冲刺的 Y 轴速度；为 0 时保持水平冲刺。
     */
    @ConfigField(value = "velocityY", defaultValue = "0")
    private String velocityY = "0";

    private PlaceholderDouble velocityPlaceholder;
    private PlaceholderDouble velocityYPlaceholder;

    /**
     * 初始化冲刺参数。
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
     * 使施法者向实体目标冲刺。
     *
     * @param execution 技能执行实例
     * @param entity 冲刺目标实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        lunge(execution, entity, entity.getPosition());
    }

    /**
     * 使施法者向位置目标冲刺。
     *
     * @param execution 技能执行实例
     * @param position 冲刺目标坐标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        lunge(execution, null, position);
    }

    private void lunge(SkillExecution execution, Entity target, Pos targetPosition) {
        Entity caster = execution.getMetadata().getCaster();
        Vec velocityVector = calculateVelocity(execution, target, caster.getPosition(), targetPosition);
        caster.setVelocity(velocityVector);
    }

    private Vec calculateVelocity(SkillExecution execution, Entity target, Pos casterPosition, Pos targetPosition) {
        double horizontalVelocity = Math.abs(velocityPlaceholder.get(execution.getMetadata(), target)) * 10;
        double verticalVelocity = velocityYPlaceholder.get(execution.getMetadata(), target) * 10;
        Vec targetDirection = targetPosition.sub(casterPosition).asVec();
        Vec horizontalDirection = new Vec(targetDirection.x(), 0.0, targetDirection.z());
        if (horizontalDirection.length() == 0.0) {
            return new Vec(0.0, verticalVelocity, 0.0);
        }

        Vec horizontalVelocityVector = horizontalDirection.normalize().mul(horizontalVelocity);
        return new Vec(horizontalVelocityVector.x(), verticalVelocity, horizontalVelocityVector.z());
    }
}
