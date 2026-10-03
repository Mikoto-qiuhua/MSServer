package org.qiuhua.server.module.skill.mechanics.particle;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.Scheduler;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.qiuhua.server.base.config.ConfigField;
import org.qiuhua.server.module.placeholder.PlaceholderDouble;
import org.qiuhua.server.module.placeholder.PlaceholderInt;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.skill.config.SkillConfig;
import org.qiuhua.server.module.skill.skills.SkillExecution;

/**
 * 让粒子在目标周围沿圆环持续环绕。
 */
public class ParticleOrbitalMechanic extends ParticlesMechanic {

    private static final int MAX_ORBIT_COUNT = 64;

    /**
     * 环绕圆环半径，单位为方块；小于 0 时按 0 处理，支持占位符。
     */
    @ConfigField(value = "radius", defaultValue = "1")
    private String radius = "1";

    /**
     * 同时环绕的粒子位置数量；取值小于等于 0 时不播放，大于 64 时按 64 处理，支持占位符。
     */
    @ConfigField(value = "orbitCount", defaultValue = "1")
    private String orbitCount = "1";

    /**
     * 环绕效果持续时间，单位为 tick；小于等于 0 时不播放，支持占位符。
     */
    @ConfigField(value = "dur", defaultValue = "100")
    private String duration = "100";

    /**
     * 更新粒子环绕位置的间隔，单位为 tick；小于等于 0 时按 1 处理，支持占位符。
     */
    @ConfigField(value = "interval", defaultValue = "1")
    private String interval = "1";

    /**
     * 每 tick 的环绕角度，单位为度；正值和负值分别控制相反方向的旋转，支持占位符。
     */
    @ConfigField(value = "rotation", defaultValue = "10")
    private String rotation = "10";

    /**
     * 环绕平面水平旋转角度，单位为度；绕 Y 轴旋转，支持占位符。
     */
    @ConfigField(value = "ringYaw", defaultValue = "0")
    private String ringYaw = "0";

    /**
     * 环绕平面垂直倾斜角度，单位为度；绕 X 轴旋转，90 度时环面竖直，支持占位符。
     */
    @ConfigField(value = "ringPitch", defaultValue = "0")
    private String ringPitch = "0";

    private PlaceholderDouble radiusPlaceholder;
    private PlaceholderInt orbitCountPlaceholder;
    private PlaceholderInt durationPlaceholder;
    private PlaceholderInt intervalPlaceholder;
    private PlaceholderDouble rotationPlaceholder;
    private PlaceholderDouble ringYawPlaceholder;
    private PlaceholderDouble ringPitchPlaceholder;

    /**
     * 初始化粒子环绕参数。
     *
     * @param config 技能配置
     */
    @Override
    public void init(SkillConfig config) {
        super.init(config);
        radiusPlaceholder = PlaceholderManager.doubleValue(radius, 1.0);
        orbitCountPlaceholder = PlaceholderManager.intValue(orbitCount, 1);
        durationPlaceholder = PlaceholderManager.intValue(duration, 100);
        intervalPlaceholder = PlaceholderManager.intValue(interval, 1);
        rotationPlaceholder = PlaceholderManager.doubleValue(rotation, 10.0);
        ringYawPlaceholder = PlaceholderManager.doubleValue(ringYaw, 0.0);
        ringPitchPlaceholder = PlaceholderManager.doubleValue(ringPitch, 0.0);
    }

    /**
     * 以实体当前位置为圆环中心启动粒子环绕。
     *
     * @param execution 技能执行实例
     * @param entity 环绕中心实体
     */
    @Override
    public void castAtEntity(SkillExecution execution, Entity entity) {
        startOrbital(execution, entity, null);
    }

    /**
     * 以指定坐标为固定圆环中心启动粒子环绕。
     *
     * @param execution 技能执行实例
     * @param position 环绕中心坐标
     */
    @Override
    public void castAtLocation(SkillExecution execution, Pos position) {
        startOrbital(execution, null, position);
    }

    /**
     * 环绕中心已应用 Y 轴偏移，发送每个采样点时不重复应用。
     *
     * @return 始终返回 false
     */
    @Override
    protected boolean appliesParticleYOffset() {
        return false;
    }

    private void startOrbital(SkillExecution execution, Entity target, Pos fixedPosition) {
        Entity caster = execution.getMetadata().getCaster();
        // Pos 不携带世界信息，固定坐标效果使用施法时所在的实例。
        Instance locationInstance = target == null && caster != null ? caster.getInstance() : null;
        if (target == null && locationInstance == null) {
            return;
        }

        int durationTicks = Math.max(0, durationPlaceholder.get(execution.getMetadata(), target));
        if (durationTicks == 0) {
            return;
        }

        int configuredOrbitCount = orbitCountPlaceholder.get(execution.getMetadata(), target);
        if (configuredOrbitCount <= 0) {
            return;
        }

        int pointCount = Math.min(configuredOrbitCount, MAX_ORBIT_COUNT);
        int intervalTicks = Math.max(1, intervalPlaceholder.get(execution.getMetadata(), target));
        double configuredRadius = radiusPlaceholder.get(execution.getMetadata(), target);
        double orbitRadius = Double.isFinite(configuredRadius) ? Math.max(0.0, configuredRadius) : 0.0;

        double rotationDegrees = rotationPlaceholder.get(execution.getMetadata(), target);
        double ringYawDegrees = ringYawPlaceholder.get(execution.getMetadata(), target);
        double ringPitchDegrees = ringPitchPlaceholder.get(execution.getMetadata(), target);
        if (!Double.isFinite(rotationDegrees)) {
            rotationDegrees = 0.0;
        }
        if (!Double.isFinite(ringYawDegrees)) {
            ringYawDegrees = 0.0;
        }
        if (!Double.isFinite(ringPitchDegrees)) {
            ringPitchDegrees = 0.0;
        }

        double rotationPerTick = Math.toRadians(rotationDegrees % 360.0);
        double phaseIncrement = Math.IEEEremainder(rotationPerTick * intervalTicks, Math.PI * 2.0);
        double yaw = Math.toRadians(ringYawDegrees);
        double pitch = Math.toRadians(ringPitchDegrees);
        double cosYaw = Math.cos(yaw);
        double sinYaw = Math.sin(yaw);
        double cosPitch = Math.cos(pitch);
        double sinPitch = Math.sin(pitch);
        double angleStep = (Math.PI * 2.0) / pointCount;
        double[] phase = {rotationPerTick};
        long[] elapsedTicks = {1};
        Task[] taskReference = new Task[1];

        Runnable tick = () -> {
            if (execution.isCancelled() || elapsedTicks[0] > durationTicks
                    || (target != null && target.isRemoved())) {
                stopTask(execution, taskReference);
                return;
            }

            Instance instance = target == null ? locationInstance : target.getInstance();
            Pos center = resolveCenter(execution, target, fixedPosition);
            if (instance == null || center == null) {
                stopTask(execution, taskReference);
                return;
            }

            Pos ringCenter = applyOffsets(execution, target, center)
                    .add(0.0, getParticleYOffset(execution, target), 0.0);
            for (int index = 0; index < pointCount; index++) {
                double angle = phase[0] + angleStep * index;
                double x = Math.cos(angle);
                double z = Math.sin(angle);
                double verticalY = -z * sinPitch;
                double verticalZ = z * cosPitch;
                Vec radialDirection = new Vec(
                        x * cosYaw + verticalZ * sinYaw,
                        verticalY,
                        -x * sinYaw + verticalZ * cosYaw
                );
                Pos particlePosition = ringCenter.add(radialDirection.mul(orbitRadius));
                Vec direction = hasConfiguredParticleDirection()
                        ? null
                        : applyDirectionReversal(radialDirection);
                playAtPosition(execution, target, particlePosition, direction, instance);
            }

            long nextElapsedTicks = elapsedTicks[0] + intervalTicks;
            if (nextElapsedTicks > durationTicks) {
                stopTask(execution, taskReference);
                return;
            }
            elapsedTicks[0] = nextElapsedTicks;
            phase[0] = Math.IEEEremainder(phase[0] + phaseIncrement, Math.PI * 2.0);
        };

        Scheduler scheduler = target == null ? locationInstance.scheduler() : target.scheduler();
        Task task = scheduler
                .buildTask(tick)
                .delay(TaskSchedule.tick(1))
                .repeat(TaskSchedule.tick(intervalTicks))
                .schedule();
        taskReference[0] = task;
        execution.registerTask(task);
    }

    private Pos resolveCenter(SkillExecution execution, Entity target, Pos fixedPosition) {
        Pos originPosition = execution.getMetadata().getOriginPos();
        if (usesOriginPosition() && originPosition != null) {
            return originPosition;
        }
        if (target == null) {
            return fixedPosition;
        }

        Pos targetPosition = target.getPosition();
        if (isUseEyeLocation()) {
            targetPosition = targetPosition.add(0.0, target.getEyeHeight(), 0.0);
        }
        return targetPosition;
    }

    private void stopTask(SkillExecution execution, Task[] taskReference) {
        Task task = taskReference[0];
        if (task != null) {
            task.cancel();
            execution.unregisterTask(task);
        }
    }
}
