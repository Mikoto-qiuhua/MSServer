package org.qiuhua.server.module.monster.ai.goal;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.ai.GoalSelector;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 避让目标行为
 * 当避让目标进入一定范围时，实体向远离目标的方向移动，
 * 直到目标超出安全距离或避让持续时间结束。
 */
public class AvoidTargetGoal extends GoalSelector {

    private static final Random random = ThreadLocalRandom.current();

    /**
     * 每次尝试执行的概率
     */
    private final double probability;

    /**
     * 避让触发的距离
     * 如果避让目标在这个范围内则进入避让状态
     */
    private final double avoidRange;

    /**
     * 安全的距离
     * 至少远离目标到此距离外才算安全，退出避让
     */
    private final double safeDistance;

    /**
     * 避让最大持续时间（毫秒）
     * 超过此时间即使目标仍在范围内也会退出避让
     */
    private final long avoidTime;

    /**
     * 避让的目标实体
     */
    private Entity targetToAvoid;

    /**
     * 上一次寻路的时间
     */
    private long lastUpdateTime = 0L;

    /**
     * 是否强制结束
     */
    private boolean forceEnd = false;

    /**
     * 上一次目标的位置
     */
    private Point lastTargetPos;

    /**
     * 避让开始的时间
     */
    private long avoidStartTime = 0L;

    /**
     * 当前AI实体引用
     */
    private final AbstractAiEntity aiEntity;

    /**
     * 避让目标行为
     * 当目标进入避让范围时，实体向远离目标的方向移动
     * @param entityCreature AI实体
     * @param config AI行为配置
     */
    public AvoidTargetGoal(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        probability = config.getMetaDouble("probability", 0.1);
        avoidRange = config.getMetaDouble("avoidRange", 5.0);
        safeDistance = config.getMetaDouble("safeDistance", 10.0);
        avoidTime = config.getMetaLong("time", 5000);
        this.aiEntity = entityCreature;
    }

    /**
     * 判断是否应该启动避让行为
     * @return 是否启动
     */
    @Override
    public boolean shouldStart() {
        if (aiEntity.isStun()) return false;

        if (probability != 1 && random.nextDouble() > probability) {
            return false;
        }

        // 从目标选择器获取避让目标
        Entity potentialTarget = findTarget();
        if (potentialTarget == null || potentialTarget.isRemoved()) return false;

        // 检查目标是否在避让触发范围内
        double distSq = entityCreature.getPosition().distanceSquared(potentialTarget.getPosition());
        if (distSq > avoidRange * avoidRange) {
            return false;
        }

        this.targetToAvoid = potentialTarget;
        return true;
    }

    /**
     * 避让行为启动时执行
     */
    @Override
    public void start() {
        lastUpdateTime = 0;
        forceEnd = false;
        avoidStartTime = TimeUtils.systemTimestamp();

        if (targetToAvoid == null || targetToAvoid.isRemoved()) {
            this.forceEnd = true;
            return;
        }

        lastTargetPos = targetToAvoid.getPosition();
        // 计算远离目标的方向并设置寻路
        Pos avoidPos = calculateAvoidPosition();
        if (avoidPos != null) {
            entityCreature.getNavigator().setPathTo(avoidPos);
        }
        MSLogger.debug("实体 {} 开始避让目标 {}", aiEntity.getDisplayNameOrType(), targetToAvoid.getUuid());
    }

    /**
     * 每tick更新避让行为
     * @param time 当前时间
     */
    @Override
    public void tick(long time) {
        // 检查是否强制结束 或 寻路冷却未到（0.5秒更新一次）
        if (forceEnd || lastUpdateTime + 500 > time) return;

        Pos targetPos = targetToAvoid.getPosition();

        // 只有目标移动到新方块时才重新寻路
        if (!targetPos.sameBlock(lastTargetPos)) {
            Pos avoidPos = calculateAvoidPosition();
            if (avoidPos != null) {
                entityCreature.getNavigator().setPathTo(avoidPos);
            }
        }

        // 检查移动是否卡死，卡死则重新寻路
        if (!checkMove(time)) {
            Pos avoidPos = calculateAvoidPosition();
            if (avoidPos != null) {
                entityCreature.getNavigator().setPathTo(avoidPos);
            }
        }

        lastUpdateTime = time;
        lastTargetPos = targetPos;
    }

    /**
     * 判断避让行为是否应该结束
     * @return 是否结束
     */
    @Override
    public boolean shouldEnd() {
        if (forceEnd || targetToAvoid == null || targetToAvoid.isRemoved() || aiEntity.isStun()) return true;

        // 目标已经超出安全距离，退出避让
        double distSq = entityCreature.getPosition().distanceSquared(targetToAvoid.getPosition());
        if (distSq >= safeDistance * safeDistance) {
            return true;
        }

        // 避让持续时间已到，退出避让
        return TimeUtils.systemTimestamp() - avoidStartTime >= avoidTime;
    }

    /**
     * 避让行为结束时执行
     */
    @Override
    public void end() {
        entityCreature.getNavigator().setPathTo(null);
        MSLogger.debug("实体 {} 结束避让目标 {}", aiEntity.getDisplayNameOrType(),
                targetToAvoid != null ? targetToAvoid.getUuid() : "null");
    }

    /**
     * 计算远离目标的方向位置
     * 从目标指向实体的方向，延伸至安全距离外
     * @return 避让目标位置，计算失败返回null
     */
    private Pos calculateAvoidPosition() {
        if (targetToAvoid == null) return null;

        Pos entityPos = entityCreature.getPosition();
        Pos targetPos = targetToAvoid.getPosition();

        // 计算从目标指向实体的方向向量
        double dx = entityPos.x() - targetPos.x();
        double dz = entityPos.z() - targetPos.z();
        double length = Math.sqrt(dx * dx + dz * dz);

        // 如果距离为0，随机选择一个方向
        if (length < 0.001) {
            double angle = random.nextDouble() * 2 * Math.PI;
            dx = Math.cos(angle);
            dz = Math.sin(angle);
            length = 1.0;
        }

        // 归一化方向向量，并延伸到安全距离外
        double nx = dx / length;
        double nz = dz / length;

        // 计算避让目标点：从当前位置沿远离方向移动一段距离
        double avoidX = entityPos.x() + nx * safeDistance;
        double avoidZ = entityPos.z() + nz * safeDistance;

        Pos avoidPos = new Pos(avoidX, entityPos.y(), avoidZ);

        // 尝试寻找可站立的地面位置
        int maxAttempts = 5;
        while (maxAttempts-- > 0) {
            if (isSolidGround(avoidPos)) {
                return avoidPos;
            }
            // 微调位置重试
            avoidPos = new Pos(
                    avoidX + (random.nextDouble() * 2 - 1) * 2,
                    entityPos.y(),
                    avoidZ + (random.nextDouble() * 2 - 1) * 2
            );
        }

        return avoidPos;
    }

    /**
     * 检测指定位置下方是否为可站立的地面
     * @param pos 待检测位置
     * @return 是否为可站立地面
     */
    private boolean isSolidGround(Pos pos) {
        Instance instance = entityCreature.getInstance();
        if (instance == null) return false;
        Block blockBelow = instance.getBlock(pos.blockX(), pos.blockY() - 1, pos.blockZ());
        return blockBelow.isSolid();
    }

    /**
     * 上一次移动的时间
     */
    private long lastMoveTime = 0;

    /**
     * 实体本身上一次的位置
     */
    private Pos lastPos = null;

    /**
     * 检查实体是否在移动，用于检测寻路卡死
     * @param time 当前时间
     * @return 是否在移动（未卡死）
     */
    private boolean checkMove(long time) {
        if (lastPos == null) {
            lastPos = entityCreature.getPosition();
            lastMoveTime = time;
            return true;
        }

        double moved = entityCreature.getPosition().distanceSquared(lastPos);
        if (moved > 0.01) {
            // 有移动，更新记录
            lastPos = entityCreature.getPosition();
            lastMoveTime = time;
            return true;
        }
        // 检查1秒内是否有移动
        return time - lastMoveTime <= 1000;
    }
}