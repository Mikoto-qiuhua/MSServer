package org.qiuhua.server.module.monster.ai.goal;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.ai.GoalSelector;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.ai.AIState;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class RandomStrollGoal extends GoalSelector {

    private static final Random random = ThreadLocalRandom.current();

    /**
     * 随机移动的范围
     */
    private final double range;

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
     * 是否基于生成点进行随机移动
     */
    private final boolean originPos;

    /**
     * 上次的时间
     */
    private long lastStroll = 0;

    private final AbstractAiEntity aiEntity;

    /**
     * 随机移动行为
     * 只有在实体本身没有目标的情况下才会进行随机移动
     * @param entityCreature
     * @param config
     */
    public RandomStrollGoal(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        range = config.getMetaDouble("range", 5.0);
        cooldown = config.getMetaLong("cooldown", 5000);
        probability = config.getMetaDouble("probability", 0.01);
        originPos = config.getMetaBoolean("originPos", true);
        this.aiEntity = entityCreature;
    }

    /**
     * 决定是否应该启动该行为
     * @return
     */
    @Override
    public boolean shouldStart() {
        if(aiEntity.isStun()) return false;
        //ai不是空闲状态就取消
        if(aiEntity.getAiState() != AIState.IDLE) return false;
        //检查冷却
        if(TimeUtils.systemTimestamp() - this.lastStroll < cooldown){
            return false;
        }
        //检查概率
        return probability == 1 || random.nextDouble() < probability;
    }

    /**
     * 行为开始时执行
     */
    @Override
    public void start() {
        //尝试随机生成位置的次数
        int maxAttempts = 10;
        while(maxAttempts-- > 0){
            //生成随机偏移
            double dx = (random.nextDouble() * 2 - 1) * range;
            double dz = (random.nextDouble() * 2 - 1) * range;
            //对于地面实体，Y偏移设为0
            double dy = 0;
            Pos target;
            if(originPos && aiEntity.getOriginPos() != null){
                target = aiEntity.getOriginPos().add(dx, dy, dz);
            }else {
                target = entityCreature.getPosition().add(dx, dy, dz);
            }
            try {
                if (isSolidGround(target) && entityCreature.getNavigator().setPathTo(target)) {
                    break;
                }
            } catch (RuntimeException exception) {
                Pos position = entityCreature.getPosition();
                MSLogger.warn("跳过本次随机巡游寻路，实体 {}（UUID {}），当前位置 ({}, {}, {})，目标位置 ({}, {}, {})，原因 {}",
                        aiEntity.getEntityName(), aiEntity.getUuid(),
                        position.x(), position.y(), position.z(), target.x(), target.y(), target.z(),
                        exception.toString());
                return;
            }
        }
        //MSLogger.debug("实体 {} 开始随机移动", aiEntity.getEntityName());
    }

    /**
     * 地面检测
     * @param pos
     * @return
     */
    private boolean isSolidGround(Pos pos) {
        Instance instance = entityCreature.getInstance();
        if (instance == null) return false;
        Block blockBelow = instance.getBlock(pos.blockX(), pos.blockY() - 1, pos.blockZ());
        return blockBelow.isSolid();
    }



    /**
     * 行为持续时每tick执行
     * @param l
     */
    @Override
    public void tick(long l) {

    }

    /**
     * 决定行为是否结束
     * @return
     */
    @Override
    public boolean shouldEnd() {
        return true;
    }

    /**
     * 行为结束时执行
     */
    @Override
    public void end() {
        this.lastStroll = TimeUtils.systemTimestamp();
        //MSLogger.debug("实体 {} 结束随机移动", aiEntity.getEntityName());
    }
}
