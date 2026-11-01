package org.qiuhua.server.module.furniture.entity;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.entity.metadata.golem.ShulkerMeta;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.config.ServerConfig;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.base.entity.cache.FurnitureEntityCache;
import org.qiuhua.server.base.entity.cache.IEntityCache;
import org.qiuhua.server.base.entity.ArmorStandModelEntity;
import org.qiuhua.server.module.furniture.FurnitureComponent;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class FurnitureModelEntity extends ArmorStandModelEntity implements IEntityCache {



    /**
     * 当前家具拥有的子实体列表
     */
    private final List<ChildEntity> childEntityList = new ArrayList<>();

    /**
     * 家具运行时组件
     */
    @Getter
    private final FurnitureComponent furniture;


    /**
     * 当前受到攻击的次数
     */
    @Getter @Setter
    private int hitTimes = 0;



    public FurnitureModelEntity(FurnitureComponent furniture) {
        super(furniture.getModelData().getId(), furniture.getModelData().getScale(), furniture.getModelData().getDisplayBoxWidth(), furniture.getModelData().getDisplayBoxHeight());
        this.furniture = furniture;
    }

    public FurnitureModelEntity(FurnitureComponent furniture, UUID uuid) {
        super(uuid, furniture.getModelData().getId(), furniture.getModelData().getScale(), furniture.getModelData().getDisplayBoxWidth(), furniture.getModelData().getDisplayBoxHeight());
        this.furniture = furniture;
    }



    /**
     * 对齐家具位置后挂载主体，并在主体模型就绪后生成全部碰撞占位子实体。
     *
     * @param instance 目标世界实例
     * @param spawnPosition 请求的家具生成位置
     * @return 家具主体、模型和全部子实体完成生成后的异步结果
     */
    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        if (furniture.isRotaryLock()) {
            spawnPosition = snapYawToCardinal(spawnPosition);
        }
        Pos blockCenterPos = new Pos(spawnPosition.blockX() + 0.5, spawnPosition.blockY(), spawnPosition.blockZ() + 0.5, spawnPosition.yaw(), spawnPosition.pitch());
        return super.setInstance(instance, blockCenterPos).thenCompose(ignored -> {
        List<Point> occupiedBlocks = furniture.getOccupiedBlocks();
        List<CompletableFuture<Void>> childSpawnFutures = new ArrayList<>(occupiedBlocks.size());
        for (Point point : occupiedBlocks) {
            int x = (int) point.x();
            int y = (int) point.y();
            int z = (int) point.z();
            ChildEntity childEntity = new ChildEntity(this, furniture.getCollisionSize());
            childSpawnFutures.add(childEntity.setInstance(instance, relativeLocationOffset(blockCenterPos, z, x, y)));
            childEntityList.add(childEntity);
        }
            return CompletableFuture.allOf(childSpawnFutures.toArray(CompletableFuture[]::new));
        });
    }

    @Override
    public void remove(){
        MSLogger.debug("在世界 {} 移除了家具 {} 位置 {}", instance, furniture.getId(), position);
        super.remove();
        childEntityList.forEach(LivingEntity::remove);
    }

    /**
     * 获取实体缓存的对象
     *
     * @return
     */
    @Override
    public AbstractEntityCache getEntityCache() {
        return new FurnitureEntityCache(this);
    }


    /**
     * 子系实体，用来作为实体方块占位的，相比于传统方块的优势是缩放可以实现非完整方块的占位
     * 虽然这样会生成大量实体，但对于ms来说，这种实体和方块没多少性能差距。
     */
    @Getter
    public static class ChildEntity extends LivingEntity{

        private final FurnitureModelEntity parent;

        public ChildEntity(FurnitureModelEntity parent, double scale) {
            super(EntityType.SHULKER);
            this.parent = parent;
            ShulkerMeta shulkerMeta = (ShulkerMeta) getEntityMeta();
            shulkerMeta.setShieldHeight((byte) 0);
            shulkerMeta.setHasNoGravity(true);
            //这里如果服务器是debug模式，则不隐藏潜影盒
            shulkerMeta.setInvisible(!ServerConfig.server_logLevel.equalsIgnoreCase("DEBUG"));
            getAttribute(Attribute.SCALE).setBaseValue(scale);
        }

    }

    /**
     * 将坐标朝向吸附到最近的四个主方向。
     *
     * @param pos 原始坐标
     * @return 吸附后的坐标
     */
    private static Pos snapYawToCardinal(Pos pos) {
        float yaw = pos.yaw();
        if (yaw > -45 && yaw <= 45) return pos.withYaw(0);
        if (yaw > 45 && yaw <= 135) return pos.withYaw(90);
        if (yaw > 135 || yaw <= -135) return pos.withYaw(180);
        return pos.withYaw(-90);
    }


    /**
     * 根据坐标朝向计算相对坐标偏移。
     *
     * @param pos 原始坐标
     * @param forward 前后偏移
     * @param right 左右偏移
     * @param up 上下偏移
     * @return 偏移后的坐标
     */
    private static Pos relativeLocationOffset(Pos pos, double forward, double right, double up) {
        double yaw = Math.toRadians(pos.yaw());
        double pitch = Math.toRadians(pos.pitch());
        double sinYaw = Math.sin(yaw);
        double cosYaw = Math.cos(yaw);
        double sinPitch = Math.sin(pitch);
        double cosPitch = Math.cos(pitch);
        return pos.add(-sinYaw * forward - cosYaw * right + sinPitch * -sinYaw * up,
                sinPitch * forward + cosPitch * up,
                cosYaw * forward - sinYaw * right + sinPitch * cosYaw * up);
    }

}

