package org.qiuhua.server.base.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.collision.CollisionUtils;
import net.minestom.server.collision.EntityCollisionResult;
import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.*;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXEntity;
import org.qiuhua.server.base.attribute.IAttribute;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.module.attribute.EntityAttributesData;
import org.qiuhua.server.module.monster.ai.AIState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Collection;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import static java.lang.Math.*;

/**
 * 智能怪物实体
 */
public abstract class AbstractAiEntity extends EntityCreature implements IAttribute, IArcartXEntity{

    @Getter
    protected final ArcartXEntity arcartXEntity = new ArcartXEntity(this);

    /**
     * 每个玩家独立的交互冷却
     */
    protected final ConcurrentHashMap<RPGPlayer, Long> interactCdMap = new ConcurrentHashMap<>();

    /**
     * 上次受到攻击的时间
     */
    @Getter @Setter
    protected long lastTimeHit = 0;

    /**
     * 这个实体的持续时间
     * null为永久持续
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    protected Integer removeDuration = null;

    /**
     * 属性数据 临时性的无需缓存
     */
    @Getter
    protected final EntityAttributesData entityAttributesData = new EntityAttributesData(this);

    /**
     * 实体当前持有的全部buff，键为buff标识。
     */
    @Getter
    protected final ConcurrentHashMap<String, AbstractBuffEffect> buffEffects = new ConcurrentHashMap<>();

    /**
     * 生成实体的位置
     */
    @Getter
    protected Pos originPos = null;


    /**
     * 是否被眩晕了 这个状态下无法移动 无法释放技能
     */
    @Getter
    protected boolean isStun = false;

    /**
     * ai当前的状态
     */
    @Getter
    protected AIState aiState = AIState.IDLE;

    /**
     * 最后一次失去目标时间
     */
    @Getter
    protected long lastLoseTargetTime = TimeUtils.systemTimestamp();

    /**
     * AI可追踪和寻路的最大范围
     */
    @Getter
    protected int followRange = 64;

    public AbstractAiEntity(EntityType entityType) {
        super(entityType);
        setCustomNameVisible(true);

    }

    public AbstractAiEntity(EntityType entityType, UUID uuid) {
        super(entityType, uuid);
        setCustomNameVisible(true);
    }

    /**
     * 切换实体的ai状态
     * @param aiState
     */
    public void setAiState(AIState aiState){
        if(aiState != this.aiState){
            this.aiState = aiState;
            MSLogger.debug("实体 {} AI状态切换为 {}", getEntityName(), aiState);
        }
    }

    @Override
    public void setTarget(@Nullable Entity target){
        if(target == null){
            super.setTarget(null);
            lastLoseTargetTime = TimeUtils.systemTimestamp();
            MSLogger.debug("实体 {} 目标已清空", getEntityName());
            return;
        }

        if(target != getTarget()){
            super.setTarget(target);
            setAiState(AIState.COMBAT);
            MSLogger.debug("实体 {} 目标切换为 {}", getEntityName(), Objects.requireNonNull(target).getUuid());
        }
    }


    /**
     * 这里重写了更新实体
     * 实现倒计时移除 当duration=0时将实体移除
     * @param time
     */
    @Override
    public void update(long time){
        if(removeDuration != null){
            if(removeDuration <= 0){
                remove();
                MSLogger.debug("实体 {} 因已达到存活时间而卸载", getEntityName());
                return;
            }else {
                removeDuration--;
            }
        }
        super.update(time);
    }


    /**
     * 获取当前实体
     *
     * @return
     */
    @Override
    public LivingEntity getEntity() {
        return this;
    }
    

    /**
     * 获取实体名称 如果没有 则返回EntityType
     * @return
     */
    public String getEntityName() {
        Component customName = get(DataComponents.CUSTOM_NAME);
        return customName == null
                ? getEntityType().name()
                : PlainTextComponentSerializer.plainText().serialize(customName);
    }


    /**
     * 设置交互cd
     * @param cd 单位是毫秒
     */
    public void setInteractCd(RPGPlayer rpgPlayer, Long cd){
        Long nowTime = TimeUtils.systemTimestamp();
        interactCdMap.put(rpgPlayer, nowTime + cd);
    }

    /**
     * 现在是否可以交互
     * @param rpgPlayer
     * @return
     */
    public boolean isInteract(RPGPlayer rpgPlayer){
        Long endTime = interactCdMap.get(rpgPlayer);
        if(endTime == null) return true;
        long nowTime = TimeUtils.systemTimestamp();
        return endTime >= nowTime;
    }

    @Override
    public boolean damage(Damage damage){
        return true;
    };

    /**
     * 设置实体的展示名称
     * @param name
     */
    public void setDisplayName(String name){
        set(DataComponents.CUSTOM_NAME, Component.text(name));
    }


    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        originPos = spawnPosition;
        return super.setInstance(instance, spawnPosition).thenRun(()->{
            arcartXEntity.playAnimation("spawn", 1, -1, -1);
        });
    }

    /**
     * 设置眩晕状态
     * @param b
     */
    public void setStun(boolean b){
        this.isStun = b;
        if(b){
            getNavigator().setPathTo(null);
        }
    }


    @Override
    public void movementTick() {
        super.movementTick(); // 保留方块碰撞等原逻辑

        //无世界实例 或 关闭碰撞时跳过
        if(getInstance() == null || !hasEntityCollision()) return;

        //检测当前实体与其他实体（非自身、同载具）的碰撞
        Collection<EntityCollisionResult> results = CollisionUtils.checkEntityCollisions(
                this,
                getVelocity(),
                1.51,
                entity -> entity != this && entity instanceof AbstractAiEntity && entity.hasEntityCollision() && isPassengerOfSameVehicle(entity),
                null
        );

        //对每个碰撞实体施加排斥力
        for(EntityCollisionResult result : results) {
            push(result.entity());
        }
    }

    /**
     * 判断两个实体是否在同一载具（乘客系统）
     */
    private boolean isPassengerOfSameVehicle(Entity entity) {
        return entity.getVehicle() == this.getVehicle();
    }

    /**
     * 对目标实体施加水平排斥力（模拟原版挤压效果）
     * @param entity 被排斥的实体
     */
    private void push(Entity entity) {
        double xa = entity.getPosition().x() - this.getPosition().x();
        double za = entity.getPosition().z() - this.getPosition().z();
        double dd = max(abs(xa), abs(za));

        if (dd >= 0.01f) {
            dd = sqrt(dd);
            xa /= dd;
            za /= dd;
            double power = 1.0 / dd;
            if (power > 1.0) power = 1.0;
            xa *= power;
            za *= power;
            xa *= 0.05;
            za *= 0.05;

            //当前实体未骑乘时，反向退让
            if(!this.hasPassenger()) {
                this.setVelocity(this.getVelocity().add(-xa, 0.0, -za));
            }
            //目标实体未骑乘时，推离
            if(!entity.hasPassenger()){
                entity.setVelocity(entity.getVelocity().add(xa, 0.0, za));
            }
        }
    }


}
