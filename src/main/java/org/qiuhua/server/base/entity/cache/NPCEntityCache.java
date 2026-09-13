package org.qiuhua.server.base.entity.cache;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.Instance;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.config.MonsterFileConfig;
import org.qiuhua.server.module.monster.entity.NPCEntity;
import org.qiuhua.server.utils.logger.MSLogger;

public class NPCEntityCache extends AbstractEntityCache {

    public NPCEntityCache(NPCEntity npcEntity) {
        super(npcEntity, npcEntity.getMonsterId(), "NPC");
    }

    /**
     * @param instance
     * @return
     */
    @Override
    public boolean spawnEntity(Instance instance) {
        Pos pos = new Pos(posX, posY, posZ, posYaw, posPitch);
        MonsterConfig monsterConfig = MonsterFileConfig.monsterConfigTemplates.get(entityConfigId);
        if(monsterConfig != null){
            NPCEntity npcEntity = new NPCEntity(uuid, entityConfigId, monsterConfig);
            npcEntity.setInstance(instance, pos);
            return true;
        }else {
            MSLogger.warn("世界 {} 在 {} 尝试生成未知的 {} 实体 {}", instance.getDimensionName(), pos, entityCacheType, entityConfigId);
            return false;
        }
    }
}
