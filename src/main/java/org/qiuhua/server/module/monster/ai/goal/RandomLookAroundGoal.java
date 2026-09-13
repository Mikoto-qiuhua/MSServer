package org.qiuhua.server.module.monster.ai.goal;

import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.ai.GoalSelector;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class RandomLookAroundGoal extends GoalSelector {

    private static final Random random = ThreadLocalRandom.current();


    /**
     * 冷却时间
     * 单位ms
     */
    private final long cooldown;

    /**
     * 每次尝试执行的概率
     */
    private final double probability;

    /**
     * 每次持续的时间
     */
    private final int time;

    private final AbstractAiEntity aiEntity;

    /**
     * 上次的时间
     */
    private long lastLook = 0;

    /**
     * 张望的方向
     */
    private Vec lookDirection;


    private int lookTime;

    /**
     * 随机观望
     * 自身没有目标 没有导航状态时触发
     * @param entityCreature
     * @param config
     */
    public RandomLookAroundGoal(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        cooldown = config.getMetaLong("cooldown", 5000);
        probability = config.getMetaDouble("probability", 0.01);
        time = config.getMetaInt("time", 40);
        this.aiEntity = entityCreature;
    }

    /**
     * @return
     */
    @Override
    public boolean shouldStart() {
        if(aiEntity.isStun()) return false;
        //有目标的情况就取消
        if(aiEntity.getTarget() != null) return false;
        //在移动也取消
        if(!entityCreature.getNavigator().isComplete()) return false;
        //检查冷却
        if(TimeUtils.systemTimestamp() - this.lastLook < cooldown){
            return false;
        }
        //检查概率
        return probability == 1 || random.nextDouble() < probability;
    }

    /**
     *
     */
    @Override
    public void start() {
        lookDirection = getRandomDirection();
        lookTime = time;
        MSLogger.debug("实体 {} 开始随机张望", aiEntity.getDisplayNameOrType());
    }

    /**
     * @param l
     */
    @Override
    public void tick(long l) {
        --this.lookTime;
        entityCreature.lookAt(lookDirection);
    }

    /**
     * @return
     */
    @Override
    public boolean shouldEnd() {
        if(aiEntity.getTarget() != null) return true;
        return lookTime < 0;
    }

    /**
     *
     */
    @Override
    public void end() {
        this.lastLook = TimeUtils.systemTimestamp();
        MSLogger.debug("实体 {} 结束随机张望", aiEntity.getDisplayNameOrType());
    }

    public Vec getRandomDirection(){
        double n = (Math.PI * 2D) * random.nextDouble();
        return new Vec((float)Math.cos(n), 0.0F, (float)Math.sin(n));
    }

}
