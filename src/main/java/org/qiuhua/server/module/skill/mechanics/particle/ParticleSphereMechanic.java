package org.qiuhua.server.module.skill.mechanics.particle;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 在目标位置生成原版粒子组成的空心球。
 */
public class ParticleSphereMechanic extends ParticlesMechanic {

    /**
     * 空心球半径，单位为方块；小于 0 时按 0 处理，支持占位符。
     */
    @ConfigField(value = "radius", defaultValue = "5")
    private String radius = "5";

    private PlaceholderDouble radiusPlaceholder;

    /**
     * 初始化空心球参数。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        radiusPlaceholder = PlaceholderManager.doubleValue(radius, 5.0);
    }

    /**
     * 在实体目标位置生成粒子空心球。
     *
     * @param execution 技能执行实例
     * @param entity 空心球中心实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        Pos center = usesOriginPosition() && execution.getMetadata().getOriginPos() != null
                ? execution.getMetadata().getOriginPos()
                : entity.getPosition();
        playSphere(execution, entity, center);
    }

    /**
     * 在位置目标生成粒子空心球。
     *
     * @param execution 技能执行实例
     * @param position 空心球中心坐标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        Pos center = usesOriginPosition() && execution.getMetadata().getOriginPos() != null
                ? execution.getMetadata().getOriginPos()
                : position;
        playSphere(execution, null, center);
    }

    /**
     * 粒子空心球已在球心处理通用 Y 轴偏移，采样点不应再次偏移。
     *
     * @return 始终返回 false
     */
    @Override
    protected boolean appliesParticleYOffset() {
        return false;
    }

    /**
     * 将每个球面采样点发送的粒子包数量固定为一个，避免 amount 与采样点数相乘。
     *
     * @param execution 技能执行实例
     * @param target 当前实体目标，可为 null
     * @return 始终返回 1
     */
    @Override
    protected int getParticleAmount(SkillExecution execution, Entity target) {
        return 1;
    }

    private void playSphere(SkillExecution execution, Entity target, Pos center) {
        int pointCount = super.getParticleAmount(execution, target);
        if(pointCount == 0) return;

        double sphereRadius = Math.max(0.0, radiusPlaceholder.get(execution.getMetadata(), target));
        Pos sphereCenter = applyOffsets(execution, target, center)
                .add(0.0, getParticleYOffset(execution, target), 0.0);
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        for(int index = 0; index < pointCount; index++) {
            double y = 1.0 - 2.0 * (index + 0.5) / pointCount;
            double horizontalRadius = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double angle = goldenAngle * index;
            Vec radialDirection = new Vec(Math.cos(angle) * horizontalRadius, y, Math.sin(angle) * horizontalRadius);
            Vec direction = hasConfiguredParticleDirection() ? null : applyDirectionReversal(radialDirection);
            playAtPosition(execution, target, sphereCenter.add(radialDirection.mul(sphereRadius)), direction);
        }
    }
}
