package org.qiuhua.server.module.monster.ai.target;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.ai.TargetSelector;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class SelfTarget extends TargetSelector {


    private final AbstractAiEntity aiEntity;

    /**
     * 选择自身当前的目标返回
     * 这个选择器必然是当前兜底的选择器
     * @param entityCreature
     * @param config
     */
    public SelfTarget(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        this.aiEntity = entityCreature;
    }

    /**
     * 当自身目标不是null 并且实体被移除的情况下 将目标设置为null
     * @return
     */
    @Override
    public @Nullable Entity findTarget() {

        Entity target = aiEntity.getTarget();
        if(target != null && target.isRemoved()){
            aiEntity.setTarget(null);
            return null;
        }

        if(target instanceof RPGPlayer rpgPlayer && rpgPlayer.getGameMode() == GameMode.CREATIVE){
            aiEntity.setTarget(null);
            return null;
        }

        if(target != null && entityCreature.getPosition().distanceSquared(target.getPosition()) < aiEntity.getFollowRange() * aiEntity.getFollowRange()){
            return target;
        }
        return null;
    }
}
