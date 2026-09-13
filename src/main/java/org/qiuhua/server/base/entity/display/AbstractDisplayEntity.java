package org.qiuhua.server.base.entity.display;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.AbstractDisplayMeta;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.entity.AbstractNoAiEntity;

import java.util.concurrent.CompletableFuture;


public abstract class AbstractDisplayEntity extends AbstractNoAiEntity {

    /**
     * 基础展示实体Meta
     */
    @Getter
    private final AbstractDisplayMeta abstractDisplayMeta;


    /**
     * 实体的朝向 默认是固定朝向
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    private AbstractDisplayMeta.BillboardConstraints billboardConstraints = AbstractDisplayMeta.BillboardConstraints.FIXED;


    /**
     * 传送或者视角改变的插值
     */
    @Getter
    @Setter
    @Accessors(chain=true)
    private Integer posRotInterpolationDuration = 1;

    public AbstractDisplayEntity(EntityType entityType) {
        super(entityType);
        getEntityMeta().setHasNoGravity(true);
        abstractDisplayMeta = (AbstractDisplayMeta) getEntityMeta();
        abstractDisplayMeta.setBrightness(15, 15);
    }


    /**
     * 写入展示朝向和插值配置后挂载展示实体。
     *
     * @param instance 目标世界实例
     * @param spawnPosition 展示实体生成位置
     * @return 展示实体挂载完成后的异步结果
     */
    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        abstractDisplayMeta.setBillboardRenderConstraints(billboardConstraints);
        abstractDisplayMeta.setPosRotInterpolationDuration(posRotInterpolationDuration);
        return super.setInstance(instance, spawnPosition);
    }






}
