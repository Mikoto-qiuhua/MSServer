package org.qiuhua.server.module.monster.entity;

import lombok.Getter;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.damage.Damage;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.base.entity.cache.IEntityCache;
import org.qiuhua.server.base.entity.cache.NPCEntityCache;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.settings.NPCEntitySettings;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.UUID;

public class NPCEntity extends AbstractMonsterEntity<NPCEntitySettings> implements IEntityCache {


    public NPCEntity(String monsterId, MonsterConfig monsterConfig) {
        this(UUID.randomUUID(), monsterId, monsterConfig);
        //关闭实体碰撞
        collidesWithEntities = false;
    }

    public NPCEntity(UUID uuid, String monsterId, MonsterConfig monsterConfig) {
        super(NPCEntitySettings.class,EntityType.VILLAGER, uuid, monsterId, monsterConfig);
        //关闭实体碰撞
        collidesWithEntities = false;
    }


    /**
     * 这里重写了更新实体
     * npc可见在这里控制相关条件
     * @param time
     */
    @Override
    public void update(long time){
        super.update(time);
        //每隔20tick检查一次可视玩家的条件
        if(getAliveTicks() % 20 == 0){
            updateViewableRule();
        }
    }

    @Override
    public boolean damage(Damage damage){
        return false;
    }


    /**
     * 设置实体的可见规则
     */
    private void setUpdateViewableRule(){
        updateViewableRule(player -> {
                    return settings.checkViewableCondition((RPGPlayer) player, this);
                }
        );
    }

    /**
     * 获取实体缓存的对象
     *
     * @return
     */
    @Override
    public AbstractEntityCache getEntityCache() {
        return new NPCEntityCache(this);
    }



}
