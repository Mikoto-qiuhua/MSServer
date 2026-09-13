package org.qiuhua.server.module.monster.ai.goal;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.ai.GoalSelector;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.ai.AIState;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.utils.logger.MSLogger;

public class LookSelfTargetGoal extends GoalSelector {


    private final AbstractAiEntity aiEntity;


    /**
     * 看向目标 只有战斗模式下才会触发
     * 必定看向怪物当前自身目标
     * @param entityCreature
     * @param config
     */
    public LookSelfTargetGoal(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        this.aiEntity = entityCreature;

    }

    /**
     * @return
     */
    @Override
    public boolean shouldStart() {
        if(aiEntity.isStun()) return false;
        if(aiEntity.getAiState() != AIState.COMBAT) return false;

        //获取当前自身目标
        Entity target  = aiEntity.getTarget();
        return target != null && target.getInstance() == entityCreature.getInstance();
    }

    /**
     *
     */
    @Override
    public void start() {
        Entity target  = aiEntity.getTarget();
        if(target != null && target.getInstance() == entityCreature.getInstance()){
            entityCreature.lookAt(target);
            //MSLogger.debug("实体 {} 开始看向目标 {}", aiEntity.getDisplayNameOrUuid(), target.getUuid());
        }
    }

    /**
     * @param l
     */
    @Override
    public void tick(long l) {

    }

    /**
     * @return
     */
    @Override
    public boolean shouldEnd() {
        return true;
    }

    /**
     *
     */
    @Override
    public void end() {

    }
}
