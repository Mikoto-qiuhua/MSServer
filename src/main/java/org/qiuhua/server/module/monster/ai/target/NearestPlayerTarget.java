package org.qiuhua.server.module.monster.ai.target;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityCreature;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.ai.TargetSelector;
import net.minestom.server.utils.Range;
import net.minestom.server.utils.entity.EntityFinder;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class NearestPlayerTarget extends TargetSelector {


    private static final Random random = ThreadLocalRandom.current();


    /**
     * 每次尝试执行的概率
     */
    private final double probability;


    private final AbstractAiEntity aiEntity;


    /**
     * 最近的玩家
     * @param entityCreature
     */
    public NearestPlayerTarget(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        probability = config.getMetaDouble("probability", 1);
        this.aiEntity = entityCreature;
    }

    /**
     * @return
     */
    @Override
    public @Nullable Entity findTarget(){
        if(probability != 1 && random.nextDouble() > probability) {
            return null;
        }
        EntityFinder finder = new EntityFinder()
                .setTargetSelector(EntityFinder.TargetSelector.NEAREST_PLAYER)
                .setStartPosition(aiEntity.getPosition())
                .setDistance(new Range.Int(0, aiEntity.getFollowRange()));
        Entity target = finder.findFirstPlayer(aiEntity.getInstance(), aiEntity.getEntity());

        if (target instanceof Player player
                && player.getGameMode() != GameMode.SURVIVAL
                && player.getGameMode() != GameMode.ADVENTURE) {
            return null;
        }

        if(target != null){
            aiEntity.setTarget(target);
            return target;
        }
        return null;
    }
}
