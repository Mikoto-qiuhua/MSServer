package org.qiuhua.server.module.skill.mechanics.particle;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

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
 * 在施法起点与目标之间生成原版粒子线。
 */
public class ParticleLineMechanic extends ParticlesMechanic {

    @ConfigField(value = "gap", defaultValue = "0.25")
    private String distanceBetween = "0.25";

    @ConfigField(value = "startOffY", defaultValue = "0")
    private String startYOffset = "0";

    @ConfigField(value = "targetOffY", defaultValue = "0")
    private String targetYOffset = "0";

    @ConfigField(value = "zigzag", defaultValue = "false")
    private boolean zigZag;

    @ConfigField(value = "zigzagCount", defaultValue = "10")
    private String zigZags = "10";

    @ConfigField(value = "zigzagRange", defaultValue = "0.2")
    private String zigZagOffset = "0.2";

    @ConfigField(value = "maxDist", defaultValue = "128")
    private String maxDistance = "128";

    private PlaceholderDouble distanceBetweenPlaceholder;
    private PlaceholderDouble startYOffsetPlaceholder;
    private PlaceholderDouble targetYOffsetPlaceholder;
    private PlaceholderInt zigZagsPlaceholder;
    private PlaceholderDouble zigZagOffsetPlaceholder;
    private PlaceholderDouble maxDistancePlaceholder;

    /**
     * 初始化粒子线参数。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        distanceBetweenPlaceholder = PlaceholderManager.doubleValue(distanceBetween, 0.25);
        startYOffsetPlaceholder = PlaceholderManager.doubleValue(startYOffset, 0.0);
        targetYOffsetPlaceholder = PlaceholderManager.doubleValue(targetYOffset, 0.0);
        zigZagsPlaceholder = PlaceholderManager.intValue(zigZags, 10);
        zigZagOffsetPlaceholder = PlaceholderManager.doubleValue(zigZagOffset, 0.2);
        maxDistancePlaceholder = PlaceholderManager.doubleValue(maxDistance, 256.0);
    }

    /**
     * 向实体目标生成粒子线。
     *
     * @param execution 技能执行实例
     * @param entity 线段终点实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        playLine(execution, entity, entity.getPosition());
    }

    /**
     * 向位置目标生成粒子线。
     *
     * @param execution 技能执行实例
     * @param position 线段终点坐标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        playLine(execution, null, position);
    }

    private void playLine(SkillExecution execution, Entity target, Pos targetPosition) {
        Pos start = usesOriginPosition() && execution.getMetadata().getOriginPos() != null
                ? execution.getMetadata().getOriginPos()
                : getCasterParticlePosition(execution);
        double startYOffset = startYOffsetPlaceholder.get(execution.getMetadata(), target)
                + getParticleYOffset(execution, target);
        start = start.add(0.0, startYOffset, 0.0);
        start = applyOffsets(execution, execution.getMetadata().getCaster(), start);
        Pos end = targetPosition.add(0.0, targetYOffsetPlaceholder.get(execution.getMetadata(), target), 0.0);
        Vec fullDirection = end.sub(start).asVec();
        double actualDistance = fullDirection.length();
        double stepDistance = Math.max(0.001, distanceBetweenPlaceholder.get(execution.getMetadata(), target));
        double maximumDistance = Math.max(0.0, maxDistancePlaceholder.get(execution.getMetadata(), target));
        double lineDistance = Math.min(actualDistance, maximumDistance);
        int pointCount = (int) Math.ceil(lineDistance / stepDistance) - 1;
        if (pointCount <= 0 || actualDistance <= 0.0) {
            return;
        }
        Vec step = fullDirection.normalize().mul(stepDistance);
        Vec particleDirection = applyDirectionReversal(fullDirection.normalize());
        List<Vec> zigZagOffsets = zigZag ? createZigZagOffsets(execution, target, pointCount) : List.of();
        Pos current = start;
        for (int index = 0; index < pointCount; index++) {
            current = current.add(step);
            Vec offset = zigZagOffsets.isEmpty() ? null : zigZagOffsets.get(index);
            Pos particlePosition = offset == null ? current : current.add(offset);
            playAtPosition(execution, target, particlePosition, particleDirection);
        }
    }

    /**
     * 粒子线已在起点处理通用 Y 轴偏移，采样点不应再次偏移。
     *
     * @return 始终返回 false
     */
    @Override
    protected boolean appliesParticleYOffset() {
        return false;
    }

    private List<Vec> createZigZagOffsets(SkillExecution execution, Entity target, int pointCount) {
        int segmentCount = Math.max(1, zigZagsPlaceholder.get(execution.getMetadata(), target));
        int pointsPerSegment = Math.max(1, pointCount / segmentCount);
        double offsetRange = Math.max(0.0, zigZagOffsetPlaceholder.get(execution.getMetadata(), target));
        Vec offset = new Vec(
                ThreadLocalRandom.current().nextDouble(-offsetRange / 2.0, offsetRange / 2.0),
                ThreadLocalRandom.current().nextDouble(-offsetRange / 2.0, offsetRange / 2.0),
                ThreadLocalRandom.current().nextDouble(-offsetRange / 2.0, offsetRange / 2.0)
        );
        return java.util.stream.IntStream.range(0, pointCount)
                .mapToObj(index -> (index / pointsPerSegment) % 2 == 0 ? offset : offset.neg())
                .toList();
    }

}
