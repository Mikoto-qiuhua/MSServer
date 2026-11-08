package org.qiuhua.server.module.monster.ai.target;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityCreature;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.ai.TargetSelector;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class LastEntityDamagerTarget extends TargetSelector {

    private static final Random random = ThreadLocalRandom.current();


    /**
     * 每次尝试执行的概率
     */
    private final double probability;


    private final AbstractAiEntity aiEntity;


    /**
     * 选择上一次攻击过自己的实体
     * 如果实体一直保持在范围内 则不进行切换
     * @param entityCreature
     * @param config
     */
    public LastEntityDamagerTarget(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        probability = config.getMetaDouble("probability", 1);
        this.aiEntity = entityCreature;
    }

    /**
     * @return
     */
    @Override
    public @Nullable Entity findTarget() {
        if(probability != 1 && random.nextDouble() > probability) {
            return null;
        }

        //尝试获取新的攻击者
        Entity target = aiEntity.getLastDamageSource() == null ? null : aiEntity.getLastDamageSource().getSource();

        if(target != null && !target.isRemoved()){
            if (target instanceof Player player
                    && player.getGameMode() != GameMode.SURVIVAL
                    && player.getGameMode() != GameMode.ADVENTURE) {
                return null;
            }
            if(entityCreature.getPosition().distanceSquared(target.getPosition()) < aiEntity.getFollowRange() * aiEntity.getFollowRange()){
                aiEntity.setTarget(target);
                return target;
            }
        }
        return null;
    }

}
