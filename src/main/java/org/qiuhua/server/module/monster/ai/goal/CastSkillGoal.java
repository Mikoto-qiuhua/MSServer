package org.qiuhua.server.module.monster.ai.goal;

import net.minestom.server.entity.Entity;
import net.minestom.server.entity.ai.GoalSelector;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.skill.skills.SkillGroup;
import org.qiuhua.server.module.monster.ai.AIState;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.skill.SkillManager;
import org.qiuhua.server.module.skill.skills.SkillMetadata;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class CastSkillGoal extends GoalSelector {
    private final Random random = ThreadLocalRandom.current();

    /**
     * 每次尝试执行的概率
     */
    private final double probability;

    /**
     * 目标的范围
     */
    private final double range;

    private final AbstractAiEntity aiEntity;

    /**
     * 技能名称
     */
    private final String skillId;

    /**
     * 当前技能目标
     */
    private Entity target;

    public CastSkillGoal(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        probability = config.getMetaDouble("probability", 0.1);
        range = config.getMetaDouble("range", 4);
        skillId = config.getMetaString("skill", "");
        this.aiEntity = entityCreature;
    }

    /**
     * @return
     */
    @Override
    public boolean shouldStart() {
        if(aiEntity.isStun()) return false;

        if(aiEntity.getAiState() != AIState.COMBAT) return false;

        if(probability != 1 && random.nextDouble() > probability) {
            return false;
        }

        //检查技能是否在冷却
        if(SkillManager.isCooldowns(skillId, entityCreature)){
            return false;
        }

        //从目标选择器获取目标
        Entity potentialTarget  = findTarget();
        if(potentialTarget  == null || potentialTarget .isRemoved()) return false;
        //检查目标的距离是否足够
        double distSq = entityCreature.getPosition().distanceSquared(potentialTarget.getPosition());
        if(distSq >= range * range){
            return false;
        }

        this.target = potentialTarget;
        return true;
    }

    /**
     *
     */
    @Override
    public void start() {
        if(aiEntity.isStun()) return;
        SkillManager.castSkill(skillId,aiEntity, aiEntity, target);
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
