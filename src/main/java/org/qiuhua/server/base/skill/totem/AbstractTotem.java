package org.qiuhua.server.base.skill.totem;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.other.ArmorStandMeta;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;
import net.minestom.server.utils.chunk.ChunkUtils;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.arcartx.util.AxBaseModelData;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.base.entity.AbstractNoAiEntity;
import org.qiuhua.server.entity.ArmorStandModelEntity;
import org.qiuhua.server.module.skill.skills.SkillMetadata;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * 图腾基类
 * <p>
 * 固定位置的区域检测实体，每 tick 检测碰撞箱内的实体和方块并触发回调。
 * 支持函数式接口回调（onStart/onEnd/onTick/onHitEntity/onHitBlock/canHitEntity），
 * 也支持子类重写抽象方法。函数式回调优先级高于抽象方法。
 * 内置 charges 命中次数限制，达到上限后图腾自动移除。
 * </p>
 */
public abstract class AbstractTotem extends ArmorStandModelEntity {

    // ==================== 回调参数（函数式接口） ====================

    /**
     * 图腾开始时的回调
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    @Nullable
    protected Consumer<Entity> onStartCallback = null;

    /**
     * 图腾结束（移除）时的回调
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    @Nullable
    protected Consumer<Entity> onEndCallback = null;

    /**
     * 图腾每tick的回调，参数为存活tick数
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    @Nullable
    protected BiConsumer<Entity, Long> onTickCallback = null;

    /**
     * 图腾命中实体时的回调，参数为 owner 和被命中的实体
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    @Nullable
    protected BiConsumer<Entity, Entity> onHitEntityCallback = null;

    /**
     * 图腾命中方块时的回调，参数为 owner 和被命中的方块
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    @Nullable
    protected BiConsumer<Entity, Block> onHitBlockCallback = null;

    /**
     * 判断实体是否可命中的回调，返回 true=可命中, false=跳过
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    @Nullable
    protected BiFunction<Entity, Entity, Boolean> canHitEntityCallback = null;

    // ==================== 基础参数 ====================

    /**
     * 生成图腾的实体
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected Entity owner;

    /**
     * 是否使用起始位置
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected boolean origin = false;

    /**
     * 是否命中方块
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected boolean inBlock = false;

    /**
     * 是否命中玩家
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected boolean inPlayer = false;

    /**
     * 是否命中施法者
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected boolean inOwner = false;

    /**
     * 是否命中非玩家实体
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected boolean inEntity = true;

    /**
     * 命中实体是否停止
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected boolean stopAtEntity = false;

    /**
     * 命中方块是否停止
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected boolean stopAtBlock = false;

    /**
     * 开始位置
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected Point startPoint;

    /**
     * 同一个实体或方块被命中的延迟（毫秒）
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected int hitDelay = 10000;

    /**
     * 命中次数限制（charges），达到后图腾自动移除
     * <p>0 或负数表示无限命中，不会自动移除</p>
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected int charges = 0;

    /**
     * onTick 回调的触发间隔，单位为 tick。
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected int tickInterval = 1;

    /**
     * 是否从图腾生成时开始累计 onTick 间隔；为 true 时首次触发需等待完整 interval 个 tick。
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    private boolean intervalFromStart = false;

    /**
     * intervalFromStart 模式下已经累计的 tick 数。
     */
    private long intervalElapsedTicks = 0;

    /**
     * 生成位置的Y轴偏移
     */
    @Setter
    @Getter
    @Accessors(chain = true)
    protected double yOffset = 0;

    /**
     * 碰撞检测的范围
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected double queryMargin = 32;

    /**
     * 当前图腾实例持有的克隆 SkillMetadata
     * <p>由 Mechanic 在构建时设置，包含当前目标和释放原点，供回调中获取</p>
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected SkillMetadata skillMetadata;

    /**
     * 剩余命中次数，-1 表示无限模式
     */
    private final AtomicInteger remainingCharges = new AtomicInteger(-1);

    /**
     * 命中的实体缓存
     */
    protected final ConcurrentHashMap<Entity, Long> hitEntityCache = new ConcurrentHashMap<>();

    /**
     * 命中的方块缓存
     */
    protected final ConcurrentHashMap<Block, Long> hitBlockCache = new ConcurrentHashMap<>();

    /**
     * 碰撞箱大小
     */
    @Getter
    @Setter
    @Accessors(chain = true)
    protected BoundingBox hitBox = new BoundingBox(0.5, 0.5, 0.5);

    /**
     * 是否渲染碰撞箱范围
     */
    @Getter
    @Setter
    @Accessors(chain = true)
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


    public AbstractTotem() {
        super();
    }

    /**
     * 生成这个图腾
     * @param owner 生成图腾的实体
     * @param startPoint 起始位置
     */
    public void spawn(Entity owner, Point startPoint) {
        this.owner = owner;
        this.intervalElapsedTicks = 0;
        setBoundingBox(hitBox);

        // 设置模型
        if(!model.isEmpty()){
            axBaseModelData = new AxBaseModelData(model, scale, hitBox.width(), hitBox.height());
        }

        // 初始化 charges
        if (this.charges > 0) {
            this.remainingCharges.set(this.charges);
        } else {
            this.remainingCharges.set(-1);
        }

        // 是否按坐标原点生成
        if (origin && skillMetadata != null) {
            this.startPoint = skillMetadata.getOriginPos().add(0, yOffset, 0);
        } else {
            this.startPoint = startPoint.asPos().add(0, yOffset, 0);
        }
        setInstance(owner.getInstance(), this.startPoint.asPos());
        onStart();
    }

    /**
     * 获取剩余命中次数
     * @return 剩余次数，-1 表示无限
     */
    public int getRemainingCharges() {
        return remainingCharges.get();
    }

    @Override
    public void update(long time) {
        if(!canContinueUpdate()) return;
        // 渲染碰撞箱大小
        if (isHitBoxDisplay) {
            renderBoundingBoxOutline();
        }

        // 是否检查方块
        if (inBlock) {
            callBlockCollision();
        }
        if(!canContinueUpdate()) return;

        // 对于实体的命中需要开启其中一个才会进行计算碰撞
        if (inPlayer || inEntity) {
            callEntityCollision();
        }
        if(!canContinueUpdate()) return;

        // 按配置间隔执行 onTick 回调
        long aliveTicks = getAliveTicks();
        if (shouldTriggerTick(aliveTicks)) {
            onTick(aliveTicks);
        }
        if(!canContinueUpdate()) return;

        super.update(time);
    }

    /**
     * 判断图腾是否仍可在当前 tick 中继续执行碰撞和回调逻辑。
     *
     * @return 图腾未移除且仍挂载在实例中时为 true
     */
    private boolean canContinueUpdate() {
        return !isRemoved() && getInstance() != null;
    }

    /**
     * 按当前首次间隔配置判断是否触发 onTick。
     *
     * @param aliveTicks 图腾当前存活 tick 数
     * @return 当前 tick 应触发回调时为 true
     */
    private boolean shouldTriggerTick(long aliveTicks) {
        int interval = Math.max(1, tickInterval);
        if (!intervalFromStart) {
            return aliveTicks % interval == 0;
        }
        if (++intervalElapsedTicks < interval) {
            return false;
        }
        intervalElapsedTicks = 0;
        return true;
    }

    // ==================== 抽象方法（子类可重写） ====================

    /**
     * 每tick执行
     * @param tick 当前存活tick数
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
     * @param hitBlock 被命中的方块
     */
    protected abstract void onHitBlock(Block hitBlock);

    /**
     * 命中实体
     * @param hitEntity 被命中的实体
     */
    protected abstract void onHitEntity(Entity hitEntity);

    /**
     * 检查实体是否满足命中条件
     * <p>子类重写此方法来定义自定义命中判定</p>
     * @param entity 待检查的目标实体
     * @return true=可以命中, false=跳过
     */
    protected abstract boolean canHitEntity(Entity entity);

    // ==================== 生命周期 ====================

    /**
     * 删除图腾
     */
    @Override
    public void remove() {
        onEnd();
        super.remove();
    }

    // ==================== 碰撞检测 ====================

    /**
     * 实体碰撞检测
     */
    private void callEntityCollision() {
        Collection<Entity> entities = getInstance().getNearbyEntities(position, Math.max(0.0, queryMargin));
        Long time = TimeUtils.systemTimestamp();
        for (Entity entity : entities) {
            if (boundingBox.intersectEntity(position, entity)) {
                // 过滤自己
                if (entity == this) continue;
                if (entity instanceof AbstractAiEntity || entity instanceof Player) {
                    // 跳过施法者
                    if (!inOwner && entity == owner) continue;

                    // 如果没开命中玩家 并且实体是玩家类型 那就跳过
                    if (!inPlayer && entity instanceof Player) continue;

                    // 如果没开命中实体 并且是非玩家类型 那就跳过
                    if (!inEntity && !(entity instanceof Player)) continue;

                    // 如果上一次命中小于间隔那就跳过
                    if (hitEntityCache.containsKey(entity) && (time - hitEntityCache.get(entity)) < hitDelay)
                        continue;

                    // 检查是否可命中
                    if (!canHitEntity(entity)) continue;

                    hitEntityCache.put(entity, time);

                    // 消耗 charges（-1 表示无限模式，不消耗）
                    if (remainingCharges.get() > 0) {
                        int remaining = remainingCharges.decrementAndGet();
                        onHitEntity(entity);
                        // charges 用尽时移除图腾
                        if (remaining == 0) {
                            remove();
                            return;
                        }
                    } else {
                        onHitEntity(entity);
                    }

                    // 启用实体碰撞停止的话则碰到第一个实体就结束
                    if (stopAtEntity) {
                        remove();
                        return;
                    }
                }
            }
        }
    }


    /**
     * 方块碰撞检测
     */
    private void callBlockCollision() {
        Instance instance = getInstance();
        if(!canContinueUpdate()) return;
        Block block = instance.getBlock(getPosition());
        if (block.isSolid()) {
            Long time = TimeUtils.systemTimestamp();
            // 如果上一次命中小于间隔那就跳过
            if (hitBlockCache.containsKey(block) && (time - hitBlockCache.get(block)) < hitDelay) {
                return;
            }
            hitBlockCache.put(block, time);
            onHitBlock(block);
            // 启用方块碰撞停止的话 在触碰到第一个方块时就结束
            if (stopAtBlock) {
                remove();
                return;
            }
        }
    }

    // ==================== 碰撞箱渲染 ====================

    /**
     * 渲染碰撞箱轮廓
     */
    private void renderBoundingBoxOutline() {
        Pos entityPos = previousPosition;

        // 计算碰撞箱在世界坐标中的位置
        double centerX = entityPos.x();
        double centerY = entityPos.y() + hitBox.height() / 2;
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
        // 底部矩形
        renderRectangle(
                new Vec(min.x(), min.y(), min.z()),
                new Vec(max.x(), min.y(), min.z()),
                new Vec(max.x(), min.y(), max.z()),
                new Vec(min.x(), min.y(), max.z()),
                Particle.ELECTRIC_SPARK
        );

        // 顶部矩形
        renderRectangle(
                new Vec(min.x(), max.y(), min.z()),
                new Vec(max.x(), max.y(), min.z()),
                new Vec(max.x(), max.y(), max.z()),
                new Vec(min.x(), max.y(), max.z()),
                Particle.ELECTRIC_SPARK
        );

        // 4条垂直线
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
        int particles = Math.max(1, (int) (distance * 4));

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
                0f, 0f, 0f,
                0f,
                1
        );
        getViewers().forEach(player -> {
            player.sendPackets(particlePacket);
        });
    }
}
