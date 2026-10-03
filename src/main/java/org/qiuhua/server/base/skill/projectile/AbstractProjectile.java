package org.qiuhua.server.base.skill.projectile;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;
import net.minestom.server.utils.chunk.ChunkUtils;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.util.AxBaseModelData;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.entity.ArmorStandModelEntity;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.TimeUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;


/**
 * 抛射物使用的实体
 * 临时先使用盔甲架模型
 */
public abstract class AbstractProjectile extends ArmorStandModelEntity {

    /**
     * 发射抛射物的实体
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected Entity shooter;

    /**
     * 是否使用起始位置发射
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean origin = false;

    /**
     * 是否命中方块
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean inBlock = false;

    /**
     * 是否命中玩家
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean inPlayer = false;

    /**
     * 是否命中施法者
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean inShooter = false;

    /**
     * 是否命中非玩家实体
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean inEntity = true;

    /**
     * 命中实体是否停止
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean stopAtEntity = false;


    /**
     * 命中方块是否停止
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean stopAtBlock = false;

    /**
     * 飞行速度
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected float speed = 1;

    /**
     * onTick 回调的触发间隔，单位为 tick。
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected int tickInterval = 1;

    /**
     * 重力
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected float gravity = 0f;


    /**
     * 开始发射位置
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected Point startPoint;

    /**
     * 发射位置是否从眼睛高度
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean isEyeHeight = false;

    /**
     * 发射位置的X轴偏移
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected double xOffset = 0;

    /**
     * 发射位置的Y轴偏移
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected double yOffset = 0;

    /**
     * 发射位置的Z轴偏移
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected double zOffset = 0;

    /**
     * 初始方向的偏航角偏移（度）
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected float yawOffset = 0;

    /**
     * 初始方向的俯仰角偏移（度）
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected float pitchOffset = 0;

    /**
     * 目标位置
     */

    @Getter
    @Setter
    @Accessors(chain=true)
    protected Point targetPoint;

    /**
     * 目标位置的 Y 轴偏移。
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected double targetYOffset = 0;

    /**
     * 飞行的距离
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected int distance = 100;

    /**
     * 同一个实体或方块被命中的延迟 毫秒
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected int hitDelay = 10000;

    /**
     * 当前抛射物实例持有的克隆 SkillMetadata
     * <p>由 Mechanic 在构建时设置，包含当前目标和释放原点，供回调中获取</p>
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected SkillMetadata skillMetadata;

    /**
     * 命中的实体缓存
     */
    protected final ConcurrentHashMap<Entity, Long> hitEntityCache = new ConcurrentHashMap<>();

    /**
     * 命中的方块缓存
     */
    protected final ConcurrentHashMap<Block, Long> hitBlockCache = new ConcurrentHashMap<>();

    /**
     * 当前速度
     */
    protected Vec velocity;

    /**
     * 是否启用追踪
     */
    protected boolean isHoming = false;

    /**
     * 追踪强度 (0.0 - 1.0)
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected float homingStrength = 0.1f;

    /**
     * 追踪范围
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected float homingRange = 99f;

    /**
     * 当前追踪的目标（可以是动态的）
     */
    protected Entity homingTarget = null;
    protected Point homingTargetPoint = null;

    /**
     * 取消追踪距离 - 到达此距离后停止追踪
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected float stopHomingDistance = 2f;

    /**
     * 碰撞箱大小
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected BoundingBox hitBox = new BoundingBox(0.5, 0.5, 0.5);

    /**
     * 是否渲染碰撞箱范围
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected boolean isHitBoxDisplay = false;

    /**
     * AX的模型id
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected String model = "";

    /**
     * AX的模型的缩放
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected double scale = 1;

    /**
     * 碰撞检测的范围
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected double queryMargin = 16;


    /**
     * 上一帧位置（用于碰撞检测）
     */
    private Pos previousPosition;

    /**
     * 命中回调期间的路径采样位置，其他时间为空。
     */
    private Pos collisionPoint;


    public AbstractProjectile(){
        super();
    }



    /**
     * 发射这个抛射物
     * <p>
     * 支持位置偏移（xOffset/yOffset/zOffset）和旋转角度偏移（yawOffset/pitchOffset）。
     * 位置偏移在发射者坐标系下应用（前后/左右/上下），
     * 旋转偏移在计算初始朝向后叠加到 yaw 和 pitch 上。
     * </p>
     * @param shooter 发射者实体
     * @param startPoint 起始位置
     * @param targetPoint 目标位置
     */
    public void shoot(Entity shooter, Point startPoint, Point targetPoint) {
        setBoundingBox(hitBox);

        // 设置模型
        if(!model.isEmpty()){
            axBaseModelData = new AxBaseModelData(model, scale, hitBox.width(), hitBox.height());
        }

        this.shooter = shooter;
        this.startPoint = startPoint;
        this.targetPoint = targetPoint;

        // 设置初始位置
        Pos spawnPos;
        // 是否按坐标原点发射
        if (origin) {
            spawnPos = startPoint.asPos();
        } else {
            double eyeH = 0;
            if (isEyeHeight) {
                eyeH = shooter.getEyeHeight();
            }
            spawnPos = shooter.getPosition().add(0, eyeH, 0);
        }

        // 应用位置偏移（在发射者坐标系下：前后=xOffset, 左右=zOffset, 上下=yOffset）
        if (xOffset != 0 || yOffset != 0 || zOffset != 0) {
            float shooterYaw = spawnPos.yaw();
            double rad = Math.toRadians(shooterYaw);
            // 前方向（yaw 朝向）
            double forwardX = -Math.sin(rad);
            double forwardZ = Math.cos(rad);
            // 右方向
            double rightX = Math.cos(rad);
            double rightZ = Math.sin(rad);
            spawnPos = spawnPos.add(
                    forwardX * xOffset + rightX * zOffset,
                    yOffset,
                    forwardZ * xOffset + rightZ * zOffset
            );
        }

        
        // 计算初始朝向
        Vec direction = targetPoint.sub(spawnPos).asVec().normalize();
        float yaw = calculateYaw(direction);
        float pitch = calculatePitch(direction);

        // 应用旋转角度偏移
        yaw += yawOffset;
        pitch += pitchOffset;

        // 根据偏移后的角度重新计算方向向量
        double radYaw = Math.toRadians(yaw);
        double radPitch = Math.toRadians(pitch);
        double cosPitch = Math.cos(radPitch);
        direction = new Vec(
                -Math.sin(radYaw) * cosPitch,
                -Math.sin(radPitch),
                Math.cos(radYaw) * cosPitch
        );

        // 设置带朝向的位置
        spawnPos = spawnPos.withView(yaw, pitch);
        setInstance(shooter.getInstance(), spawnPos);

        // 计算速度方向
        this.velocity = direction.mul(speed / 10);
        this.previousPosition = spawnPos;


        onStart();
    }

    /**
     * 取消追踪,按当前方向继续飞行
     */
    public void cancelHoming() {
        this.isHoming = false;
        onHomingCanceled();
    }

    /**
     * 设置追踪实体
     * @param entity
     */
    public void setHoming(Entity entity){
        this.isHoming = true;
        this.homingTarget = entity;
    }

    /**
     * 设置追踪坐标
     * @param point
     */
    public void setHoming(Point point){
        this.isHoming = true;
        this.homingTargetPoint = point;
    }


    @Override
    public void update(long time){
        if(!canContinueUpdate()) return;
        //保存上一帧位置（必须在任何移动之前）
        this.previousPosition = getPosition();
        //渲染碰撞箱大小
        if(isHitBoxDisplay){
            renderBoundingBoxOutline();
        }

        // 持续应用追踪逻辑
        if (isHoming) {
            applyContinuousHoming();
        }

        // 应用重力
        velocity = velocity.add(0, -(gravity * 0.001), 0);

        // 更新位置（手动控制）
        Pos currentPos = getPosition();
        Pos newPos = currentPos.add(velocity);

        // 更新朝向
        float yaw = calculateYaw(velocity.normalize());
        float pitch = calculatePitch(velocity.normalize());
        newPos = newPos.withView(yaw, pitch);

        teleport(newPos);

        // 沿本 tick 的位移逐段检测，避免高速抛射物越过目标。
        checkPathCollisions(currentPos, newPos);
        if(!canContinueUpdate()) return;

        // 按配置间隔执行 onTick 回调
        long aliveTicks = getAliveTicks();
        if (tickInterval == 1 || aliveTicks % tickInterval == 0) {
            onTick(aliveTicks);
        }
        if(!canContinueUpdate()) return;

        // 检查是否超出范围
        if (currentPos.distanceSquared(startPoint) > distance*distance) {
            remove();
        }
        super.update(time);
    }

    /**
     * 判断抛射物是否仍可在当前 tick 中继续执行物理和碰撞逻辑。
     *
     * @return 实体未移除且仍挂载在实例中时为 true
     */
    private boolean canContinueUpdate(){
        return !isRemoved() && getInstance() != null;
    }

    /**
     * 获取当前命中采样位置；非命中回调期间返回实体当前位置。
     *
     * @return 当前命中位置或抛射物位置
     */
    protected Pos getCollisionPoint() {
        return collisionPoint != null ? collisionPoint : getPosition();
    }



    /**
     * 持续追踪逻辑 - 超平滑版本
     */
    private void applyContinuousHoming() {
        if (!isHoming) return; // 如果已经取消追踪,直接返回

        Pos currentPos = getPosition();

        Point currentTarget = getCurrentTargetPosition();
        if (currentTarget == null) return;

        double distanceToTarget = currentPos.distance(currentTarget);

        // 检查是否到达取消追踪距离
        if (distanceToTarget <= stopHomingDistance) {
            cancelHoming(); // 取消追踪
            return;
        }

        // 检查目标是否在追踪范围内
        if (distanceToTarget > homingRange) {
            return;
        }

        // 计算指向目标的方向
        Vec toTarget = currentTarget.sub(currentPos).asVec().normalize();

        // 当前飞行方向
        Vec currentDirection = velocity.normalize();

        // 使用追踪强度进行平滑转向
        Vec newDirection = currentDirection.mul(1.0f - homingStrength)  // 保持大部分当前方向
                .add(toTarget.mul(homingStrength))  // 添加目标方向
                .normalize();

        // 更新速度方向
        double currentSpeed = velocity.length();
        this.velocity = newDirection.mul(currentSpeed);

        onHomingUpdate();
    }

    /**
     * 追踪取消时执行
     */
    protected void onHomingCanceled() {
        // 可以在这里添加特效,比如改变粒子颜色表示锁定完成
        var particlePacket = new ParticlePacket(
                Particle.HAPPY_VILLAGER, // 绿色星星表示锁定完成
                (float) position.x(), (float) position.y(), (float) position.z(),
                0.3f, 0.3f, 0.3f,
                0f, 5
        );
        instance.sendGroupedPacket(particlePacket);
    }

    /**
     * 追踪更新时执行
     */
    protected void onHomingUpdate() {
        // 可以在这里添加追踪时的特效,比如不同的粒子颜色
        var particlePacket = new ParticlePacket(
                Particle.HEART,
                (float) position.x(), (float) position.y(), (float) position.z(),
                0.2f, 0.2f, 0.2f,
                0f, 1
        );
        instance.sendGroupedPacket(particlePacket);
    }

    /**
     * 每tick执行
     */
    protected abstract void onTick(long tick);

    /**
     * 结束时执行
     */
    protected abstract void onEnd();

    /**
     * 开始时执行
     */
    protected abstract void onStart();

    /**
     * 命中方块
     * @param hitBlock
     */
    protected abstract void onHitBlock(Block hitBlock);

    /**
     * 命中实体
     * @param hitEntity
     */
    protected abstract void onHitEntity(Entity hitEntity);

    /**
     * 检查实体是否满足命中条件
     * 子类重写此方法来定义自定义命中判定
     *
     * @param entity 待检查的目标实体
     * @return true=可以命中, false=跳过
     */
    protected abstract boolean canHitEntity(Entity entity);


    /**
     * 删除抛射物
     */
    @Override
    public void remove(){
        onEnd();
        super.remove();
    }





    /**
     * 按碰撞箱最短边的一半采样飞行路径，候选实体只查询一次。
     */
    private void checkPathCollisions(Pos start, Pos end) {
        boolean checkEntities = inPlayer || inEntity;
        if (!inBlock && !checkEntities) return;

        Vec movement = end.sub(start).asVec();
        double length = movement.length();
        double step = Math.min(boundingBox.width(), Math.min(boundingBox.height(), boundingBox.depth())) / 2.0;
        if (!(step > 0)) step = 0.25;
        int samples = Math.max(1, (int) Math.ceil(length / step));

        Collection<Entity> entities = List.of();
        if (checkEntities) {
            Point midpoint = start.add(movement.mul(0.5));
            double range = Math.max(0.0, queryMargin) + length / 2.0;
            entities = new ArrayList<>(getInstance().getNearbyEntities(midpoint, range));
            entities.removeIf(entity -> !(entity instanceof AbstractAiEntity || entity instanceof Player));
        }
        if (!inBlock && entities.isEmpty()) return;

        long time = TimeUtils.systemTimestamp();
        Pos previousBlockSample = null;
        for (int i = 1; i <= samples; i++) {
            Pos sample = i == samples ? end : start.add(movement.mul((double) i / samples)).withView(end.yaw(), end.pitch());
            if (inBlock && (previousBlockSample == null || !sample.sameBlock(previousBlockSample))) {
                callBlockCollision(sample, time);
                previousBlockSample = sample;
            }
            if (!canContinueUpdate()) return;
            if (checkEntities) callEntityCollision(sample, entities, time);
            if (!canContinueUpdate()) return;
        }
    }

    /**
     * 检查路径采样点与候选实体的碰撞，同一实体在当前 tick 只命中一次。
     */
    private void callEntityCollision(Pos sample, Collection<Entity> entities, long time) {
        for (Iterator<Entity> iterator = entities.iterator(); iterator.hasNext(); ) {
            Entity entity = iterator.next();
            if (!inShooter && entity == shooter) continue;
            if (!inPlayer && entity instanceof Player) continue;
            if (!inEntity && !(entity instanceof Player)) continue;
            if (!boundingBox.intersectEntity(sample, entity)) continue;

            Long lastHit = hitEntityCache.get(entity);
            if (lastHit != null && time - lastHit < hitDelay) continue;
            if (!canHitEntity(entity)) continue;

            iterator.remove();
            hitEntityCache.put(entity, time);
            Pos previousCollisionPoint = collisionPoint;
            collisionPoint = sample;
            try {
                onHitEntity(entity);
                if (!canContinueUpdate()) return;
                if (stopAtEntity) {
                    remove();
                    return;
                }
            } finally {
                collisionPoint = previousCollisionPoint;
            }
        }
    }

    /**
     * 检查路径采样点所在的方块。
     */
    private void callBlockCollision(Pos sample, long time) {
        Block block = instance.getBlock(sample);
        if (!block.isSolid()) return;

        Long lastHit = hitBlockCache.get(block);
        if (lastHit != null && time - lastHit < hitDelay) return;

        hitBlockCache.put(block, time);
        Pos previousCollisionPoint = collisionPoint;
        collisionPoint = sample;
        try {
            onHitBlock(block);
            if (!canContinueUpdate()) return;
            if (stopAtBlock) remove();
        } finally {
            collisionPoint = previousCollisionPoint;
        }
    }


    /**
     * 获取当前追踪目标的位置
     */
    @Nullable
    private Point getCurrentTargetPosition() {
        // 优先使用实体目标
        if (homingTarget != null && !homingTarget.isRemoved()) {
            return homingTarget.getPosition().add(0, targetYOffset, 0);
        }
        // 其次使用固定目标点
        if(homingTargetPoint != null) {
            return homingTargetPoint;
        }
        return null;
    }

    /**
     * 根据方向向量计算yaw（水平旋转角度）
     */
    private float calculateYaw(Vec direction) {
        return (float) Math.toDegrees(Math.atan2(-direction.x(), direction.z()));
    }

    /**
     * 根据方向向量计算pitch（垂直旋转角度）
     */
    private float calculatePitch(Vec direction) {
        double horizontalDistance = Math.sqrt(direction.x() * direction.x() + direction.z() * direction.z());
        return (float) Math.toDegrees(Math.atan2(-direction.y(), horizontalDistance));
    }







    /**
     * 渲染碰撞箱轮廓
     */
    private void renderBoundingBoxOutline() {
        Pos entityPos = previousPosition;

        // 计算碰撞箱在世界坐标中的位置
        double centerX = entityPos.x();
        double centerY = entityPos.y() + hitBox.height() / 2; // 因为BoundingBox底部在y=0
        double centerZ = entityPos.z();

        double halfWidth = hitBox.width() / 2;
        double halfHeight = hitBox.height() / 2;
        double halfDepth = hitBox.depth() / 2;

        // 计算最小和最大点
        Point min = new Vec(centerX - halfWidth, centerY - halfHeight, centerZ - halfDepth);
        Point max = new Vec(centerX + halfWidth, centerY + halfHeight, centerZ + halfDepth);

        // 渲染整个碰撞箱轮廓
        renderBoundingBox(min, max);
    }

    /**
     * 渲染边界框
     */
    private void renderBoundingBox(Point min, Point max) {
        // 底部矩形（红色粒子）
        renderRectangle(
                new Vec(min.x(), min.y(), min.z()),
                new Vec(max.x(), min.y(), min.z()),
                new Vec(max.x(), min.y(), max.z()),
                new Vec(min.x(), min.y(), max.z()),
                Particle.ELECTRIC_SPARK  // 红色火焰粒子
        );

        // 顶部矩形（绿色粒子）
        renderRectangle(
                new Vec(min.x(), max.y(), min.z()),
                new Vec(max.x(), max.y(), min.z()),
                new Vec(max.x(), max.y(), max.z()),
                new Vec(min.x(), max.y(), max.z()),
                Particle.ELECTRIC_SPARK  // 绿色星星粒子
        );

        // 4条垂直线（蓝色粒子）
        renderLine(new Vec(min.x(), min.y(), min.z()), new Vec(min.x(), max.y(), min.z()), Particle.ELECTRIC_SPARK);
        renderLine(new Vec(max.x(), min.y(), min.z()), new Vec(max.x(), max.y(), min.z()), Particle.ELECTRIC_SPARK);
        renderLine(new Vec(min.x(), min.y(), max.z()), new Vec(min.x(), max.y(), max.z()), Particle.ELECTRIC_SPARK);
        renderLine(new Vec(max.x(), min.y(), max.z()), new Vec(max.x(), max.y(), max.z()), Particle.ELECTRIC_SPARK);
    }

    /**
     * 渲染矩形边框
     */
    private void renderRectangle(Point p1, Point p2, Point p3, Point p4, Particle particle) {
        renderLine(p1, p2, particle);
        renderLine(p2, p3, particle);
        renderLine(p3, p4, particle);
        renderLine(p4, p1, particle);
    }

    /**
     * 渲染两点之间的线段
     */
    private void renderLine(Point start, Point end, Particle particle) {
        double distance = start.distance(end);
        int particles = Math.max(1, (int) (distance * 4)); // 每格8个粒子,至少1个

        Vec direction = end.sub(start).asVec().normalize();
        double step = distance / (particles - 1);
        for (int i = 0; i < particles; i++) {
            Point particlePos = start.add(direction.mul(step * i));
            spawnBoundingBoxParticle(particlePos, particle);
        }
    }

    /**
     * 在指定位置生成粒子
     */
    private void spawnBoundingBoxParticle(Point position, Particle particle) {
        var particlePacket = new ParticlePacket(
                particle,
                (float) position.x(), (float) position.y(), (float) position.z(),
                0f, 0f, 0f, // 无偏移
                0f,          // particleData
                1            // particleCount
        );
        getViewers().forEach(player -> {
            player.sendPackets(particlePacket);
        });
    }


}
