package org.qiuhua.server.base.entity.cache;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.module.furniture.FurnitureComponent;
import org.qiuhua.server.module.furniture.FurnitureManager;
import org.qiuhua.server.module.furniture.entity.FurnitureModelEntity;
import org.qiuhua.server.utils.logger.MSLogger;

public class FurnitureEntityCache extends AbstractEntityCache {

    public FurnitureEntityCache(FurnitureModelEntity furnitureModelEntity) {
        super(furnitureModelEntity, furnitureModelEntity.getFurniture().getId(), "家具");

    }

    /**
     *
     */
    @Override
    public boolean spawnEntity(Instance instance) {
        Pos pos = new Pos(posX, posY, posZ, posYaw, posPitch);
        FurnitureComponent furniture = FurnitureManager.getFurniture(entityConfigId);
        if(furniture == null){
            MSLogger.warn("世界 {} 在 {} 尝试生成未知的 {} 实体 {}", instance.getDimensionName(), pos, entityCacheType, entityConfigId);
            return  false;
        }
        FurnitureModelEntity furnitureModelEntity = new FurnitureModelEntity(furniture, uuid);
        furnitureModelEntity.setInstance(instance, pos);
        return true;
    }


}
