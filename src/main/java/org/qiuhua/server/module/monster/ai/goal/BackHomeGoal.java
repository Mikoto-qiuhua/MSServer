package org.qiuhua.server.module.monster.ai.goal;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.ai.GoalSelector;
import net.minestom.server.entity.attribute.Attribute;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.ai.AIState;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class BackHomeGoal extends GoalSelector {


    private static final Random random = ThreadLocalRandom.current();

    /**
     * 每次尝试执行的概率
     */
    private final double probability;

    /**
     * 是否回复生命值
     */
    private final boolean health;

    /**
     * 是否tp回去
     * 不是tp回去的话则尝试寻路回去 寻路回去时会一直寻找目标
     * 如果中途寻找到目标则重新回到战斗模式
     */
    private final boolean teleport;

    /**
     * 距离出生点的范围
     */
    private final double range;

    /**
     * 目标丢失时间
     */
    private final long targetLostTime;

    /**
     * 上一次寻路的时间
     */
    private long lastUpdateTime = 0L;

    /**
     * 是否强制结束
     */
    private boolean forceEnd = false;

    private final AbstractAiEntity aiEntity;





    public BackHomeGoal(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        range = config.getMetaDouble("range", 64);
        targetLostTime = config.getMetaLong("targetLostTime", 10000);
        probability = config.getMetaDouble("probability", 0.1);
        health = config.getMetaBoolean("health", true);
        teleport = config.getMetaBoolean("teleport", true);
        this.aiEntity = entityCreature;
    }

    /**
     * @return
     */
    @Override
    public boolean shouldStart() {
        if(aiEntity.isStun() || aiEntity.getAiState() != AIState.COMBAT || aiEntity.getTarget() != null) return false;

        if(probability != 1 && random.nextDouble() > probability) {
            return false;
        }
        //检查距离
        double distSq = aiEntity.getPosition().distanceSquared(aiEntity.getOriginPos());
        if(range > -1 && distSq < range * range){
            return false;
        }
        //检查目标超时
        return TimeUtils.systemTimestamp() > targetLostTime + aiEntity.getLastLoseTargetTime();
    }

    /**
     *
     */
    @Override
    public void start() {
        forceEnd = false;
        lastUpdateTime = 0;
        if(teleport){
            aiEntity.teleport(aiEntity.getOriginPos());
        }else {
            aiEntity.getNavigator().setPathTo(aiEntity.getOriginPos());
        }
        if(health){
            aiEntity.heal();
        }
        aiEntity.setAiState(AIState.RETURN_HOME);
        MSLogger.debug("实体 {} 开始回到出生点", aiEntity.getDisplayNameOrType());
    }

    /**
     * @param time
     */
    @Override
    public void tick(long time) {
        //检查是否停止 检查寻路冷却 0.5秒一次
        if(forceEnd || lastUpdateTime + 500 > time) return;

        //检查到移动卡死重新寻路
        if(!checkMove(time)){
            aiEntity.getNavigator().setPathTo(aiEntity.getOriginPos());
            //MSLogger.debug("实体 {} 更新目标 {} 位置", aiEntity.getDisplayNameOrUuid(), target.getUuid());
        }

        lastUpdateTime = time;
    }

    /**
     * @return
     */
    @Override
    public boolean shouldEnd() {
        //中途发现新的目标 立即结束回家
        if(findTarget() != null){
            return true;
        }
        //已经到家
        if(aiEntity.getPosition().distanceSquared(aiEntity.getOriginPos()) <= 5 * 5){
            aiEntity.setAiState(AIState.IDLE);
            return true;
        }

        return false;
    }

    /**
     *
     */
    @Override
    public void end() {
        aiEntity.getNavigator().setPathTo(null);
        MSLogger.debug("实体 {} 结束回到出生点", aiEntity.getDisplayNameOrType());
    }













    /**
     * 上一次移动的时间
     */
    private long lastMoveTime = 0;

    /**
     * 实体本身上一次的位置
     */
    private Pos lastPos = null;

    //检查是否在移动
    private boolean checkMove(long time) {
        if(lastPos == null){
            lastPos = entityCreature.getPosition();
            lastMoveTime = time;
            return true; //初始化，未卡死
        }

        double moved = entityCreature.getPosition().distanceSquared(lastPos);
        if(moved > 0.01){
            //有移动，更新记录
            lastPos = entityCreature.getPosition();
            lastMoveTime = time;
            return true; //未卡死
        }
        //检查1秒内是否有移动
        return time - lastMoveTime <= 1000;// 1秒内没有移动则
    }

}
