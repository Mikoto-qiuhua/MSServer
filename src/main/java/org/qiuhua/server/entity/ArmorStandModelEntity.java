package org.qiuhua.server.entity;

import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.other.ArmorStandMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.TaskSchedule;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.entity.AbstractNoAiEntity;
import org.qiuhua.server.arcartx.util.AxBaseModelData;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;


/**
 * 使用盔甲架作为载体
 * 套AX模型的实体
 */
public class ArmorStandModelEntity extends AbstractNoAiEntity {


    @Getter
    protected AxBaseModelData axBaseModelData = null;

    @Getter
    private final ArmorStandMeta armorStandMeta;

    public ArmorStandModelEntity(String model, double scale, double displayBoxWidth, double displayBoxHeight){
        super(EntityType.ARMOR_STAND);
        axBaseModelData = new AxBaseModelData(model, scale, displayBoxWidth, displayBoxHeight);

        armorStandMeta = (ArmorStandMeta) getEntityMeta();
        armorStandMeta.setInvisible(true);
        armorStandMeta.setMarker(false);
        armorStandMeta.setHasNoGravity(true);
        armorStandMeta.setSmall(true);
    }

    public ArmorStandModelEntity(UUID uuid, String model, double scale, double displayBoxWidth, double displayBoxHeight){
        super(EntityType.ARMOR_STAND, uuid);
        axBaseModelData = new AxBaseModelData(model, scale, displayBoxWidth, displayBoxHeight);

        armorStandMeta = (ArmorStandMeta) getEntityMeta();
        armorStandMeta.setInvisible(true);
        armorStandMeta.setMarker(false);
        armorStandMeta.setHasNoGravity(true);
        armorStandMeta.setSmall(true);
    }

    public ArmorStandModelEntity(){
        super(EntityType.ARMOR_STAND);
        armorStandMeta = (ArmorStandMeta) getEntityMeta();
        armorStandMeta.setInvisible(true);
        armorStandMeta.setMarker(false);
        armorStandMeta.setHasNoGravity(true);
        armorStandMeta.setSmall(true);
    }



    /**
     * 挂载盔甲架实体，并在主体挂载成功后应用模型数据和可见状态。
     *
     * @param instance 目标世界实例
     * @param spawnPosition 实体生成位置
     * @return 盔甲架主体和模型初始化完成后的异步结果
     */
    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        return super.setInstance(instance, spawnPosition).thenRun(() -> {
            if(axBaseModelData != null){
                armorStandMeta.setInvisible(false);
                arcartXEntity.setModel(axBaseModelData.getId(), axBaseModelData.getScale());
                arcartXEntity.playAnimation("spawn", 1, -1, -1);
                if(axBaseModelData.getDisplayBoxWidth() > 0 && axBaseModelData.getDisplayBoxHeight() > 0){
                    arcartXEntity.setSize(axBaseModelData.getDisplayBoxWidth(), axBaseModelData.getDisplayBoxHeight());
                }
            }
        });
    }





}
