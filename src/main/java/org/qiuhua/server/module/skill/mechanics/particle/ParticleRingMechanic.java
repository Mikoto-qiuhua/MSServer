package org.qiuhua.server.module.skill.mechanics.particle;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 在目标位置按配置角度生成原版粒子圆环；非零角度才会应用施法者朝向。
 */
public class ParticleRingMechanic extends ParticlesMechanic {

    /**
     * 圆环半径，单位为方块；小于 0 时按 0 处理。
     */
    @ConfigField(value = "radius", defaultValue = "10")
    private String radius = "10";

    /**
     * 圆环等角度采样点数量；小于等于 0 时不播放粒子。
     */
    @ConfigField(value = "points", defaultValue = "8")
    private String points = "8";

    /**
     * 圆环水平旋转角度，单位为度；非零时参与基于施法者朝向的局部旋转，支持占位符。
     */
    @ConfigField(value = "ringYaw", defaultValue = "0")
    private String ringYaw = "0";

    /**
     * 圆环垂直倾斜角度，单位为度；非零时参与基于施法者朝向的局部旋转，支持占位符。
     */
    @ConfigField(value = "ringPitch", defaultValue = "0")
    private String ringPitch = "0";

    private PlaceholderDouble radiusPlaceholder;
    private PlaceholderInt pointsPlaceholder;
    private PlaceholderDouble ringYawPlaceholder;
    private PlaceholderDouble ringPitchPlaceholder;

    /**
     * 初始化粒子圆环参数。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        radiusPlaceholder = PlaceholderManager.doubleValue(radius, 10.0);
        pointsPlaceholder = PlaceholderManager.intValue(points, 8);
        ringYawPlaceholder = PlaceholderManager.doubleValue(ringYaw, 0.0);
        ringPitchPlaceholder = PlaceholderManager.doubleValue(ringPitch, 0.0);
    }

    /**
     * 在实体目标位置生成粒子圆环。
     *
     * @param execution 技能执行实例
     * @param entity 圆环中心实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        Pos center = usesOriginPosition() && execution.getMetadata().getOriginPos() != null
                ? execution.getMetadata().getOriginPos()
                : entity.getPosition();
        playRing(execution, entity, center);
    }

    /**
     * 在位置目标生成粒子圆环。
     *
     * @param execution 技能执行实例
     * @param position 圆环中心坐标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        Pos center = usesOriginPosition() && execution.getMetadata().getOriginPos() != null
                ? execution.getMetadata().getOriginPos()
                : position;
        playRing(execution, null, center);
    }

    /**
     * 粒子圆环在圆心处理通用 Y 轴偏移，采样点不应再次偏移。
     *
     * @return 始终返回 false
     */
    @Override
    protected boolean appliesParticleYOffset() {
        return false;
    }

    private void playRing(SkillExecution execution, Entity target, Pos center) {
        int pointCount = Math.max(0, pointsPlaceholder.get(execution.getMetadata(), target));
        if (pointCount == 0) {
            return;
        }

        double ringRadius = Math.max(0.0, radiusPlaceholder.get(execution.getMetadata(), target));
        Pos ringCenter = applyOffsets(execution, target, center)
                .add(0.0, getParticleYOffset(execution, target), 0.0);
        double ringYawDegrees = ringYawPlaceholder.get(execution.getMetadata(), target);
        double ringPitchDegrees = ringPitchPlaceholder.get(execution.getMetadata(), target);
        double casterYaw = 0.0;
        double casterPitch = 0.0;
        if (ringYawDegrees != 0.0 || ringPitchDegrees != 0.0) {
            Pos casterPosition = execution.getMetadata().getCaster().getPosition();
            casterYaw = Math.toRadians(casterPosition.yaw());
            casterPitch = Math.toRadians(casterPosition.pitch());
        }
        double ringYaw = Math.toRadians(ringYawDegrees);
        double ringPitch = Math.toRadians(ringPitchDegrees);
        double cosCasterYaw = Math.cos(casterYaw);
        double sinCasterYaw = Math.sin(casterYaw);
        double cosCasterPitch = Math.cos(casterPitch);
        double sinCasterPitch = Math.sin(casterPitch);
        double cosRingYaw = Math.cos(ringYaw);
        double sinRingYaw = Math.sin(ringYaw);
        double cosRingPitch = Math.cos(ringPitch);
        double sinRingPitch = Math.sin(ringPitch);
        double angleStep = (Math.PI * 2.0) / pointCount;
        for (int index = 0; index < pointCount; index++) {
            double angle = angleStep * index;
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            // 先在施法者局部坐标中应用圆环角度，再转换到施法者的 yaw/pitch 朝向。
            double tiltedY = -z * sinRingPitch;
            double tiltedZ = z * cosRingPitch;
            double rotatedX = x * cosRingYaw - tiltedZ * sinRingYaw;
            double rotatedZ = x * sinRingYaw + tiltedZ * cosRingYaw;
            double pitchedY = tiltedY * cosCasterPitch - rotatedZ * sinCasterPitch;
            double pitchedZ = tiltedY * sinCasterPitch + rotatedZ * cosCasterPitch;
            Vec radialDirection = new Vec(
                    rotatedX * cosCasterYaw - pitchedZ * sinCasterYaw,
                    pitchedY,
                    rotatedX * sinCasterYaw + pitchedZ * cosCasterYaw
            );
            Pos particlePosition = ringCenter.add(radialDirection.mul(ringRadius));
            playAtPosition(execution, target, particlePosition, applyDirectionReversal(radialDirection));
        }
    }
}
