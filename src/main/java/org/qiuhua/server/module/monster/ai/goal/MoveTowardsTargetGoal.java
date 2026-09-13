package org.qiuhua.server.module.monster.ai.goal;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.ai.GoalSelector;
import org.qiuhua.server.base.entity.AbstractAiEntity;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class MoveTowardsTargetGoal extends GoalSelector {

    private static final Random random = ThreadLocalRandom.current();

    /**
     * 每次尝试执行的概率
     */
    private final double probability;

    /**
     * 靠近到目标多少距离停止
     */
    private final double distance;

    /**
     * 当前尝试走向的实体
     */
    private Entity target;

    /**
     * 上一次寻路的时间
     */
    private long lastUpdateTime = 0L;

    /**
     * 是否强制结束
     */
    private boolean forceEnd = false;

    /**
     * 上一次目标的位置
     */
    private Point lastTargetPos;

    private final AbstractAiEntity aiEntity;

    /**
     * 走向目标
     * @param entityCreature
     * @param config
     */
    public MoveTowardsTargetGoal(AbstractAiEntity entityCreature, MonsterConfig.AISelectorConfig config) {
        super(entityCreature);
        probability = config.getMetaDouble("probability", 0.1);
        distance = config.getMetaDouble("distance", -1);
        this.aiEntity = entityCreature;
    }

    /**
     * @return
     */
    @Override
    public boolean shouldStart() {
        if(aiEntity.isStun()) return false;

        if(probability != 1 && random.nextDouble() > probability) {
            return false;
        }

        //从目标选择器获取目标
        Entity potentialTarget  = findTarget();
        if(potentialTarget == null || potentialTarget.isRemoved()) return false;

        //检查目标的距离是否足够
        double distSq = entityCreature.getPosition().distanceSquared(potentialTarget.getPosition());
        if(distSq >= aiEntity.getFollowRange() * aiEntity.getFollowRange()){
            return false;
        }

        if(distance > -1  && distSq < distance * distance){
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
        lastUpdateTime = 0;
        forceEnd = false;
        if(target == null || target.isRemoved()) {
            this.forceEnd = true;
            return;
        }
        lastTargetPos = target.getPosition();
        entityCreature.getNavigator().setPathTo(lastTargetPos);
        MSLogger.debug("实体 {} 开始走向目标 {}", aiEntity.getDisplayNameOrType(), target.getUuid());
    }


    /**
     * @param time
     */
    @Override
    public void tick(long time) {
        //检查是否停止 检查寻路冷却 0.5秒一次
        if(forceEnd || lastUpdateTime + 500 > time) return;

        Pos targetPos = target.getPosition();

        //只有目标移动到新方块时才重新寻路
        if(!targetPos.sameBlock(lastTargetPos)) {
            entityCreature.getNavigator().setPathTo(targetPos);
            //MSLogger.debug("实体 {} 更新目标 {} 位置", aiEntity.getDisplayNameOrUuid(), target.getUuid());
        }

        //检查到移动卡死重新寻路
        if(!checkMove(time)){
            aiEntity.getNavigator().setPathTo(targetPos);
            //MSLogger.debug("实体 {} 更新目标 {} 位置", aiEntity.getDisplayNameOrUuid(), target.getUuid());
        }

        lastUpdateTime = time;
        lastTargetPos = targetPos;
    }

    /**
     * @return
     */
    @Override
    public boolean shouldEnd() {
        if(forceEnd || target == null || target.isRemoved() || aiEntity.isStun()) return true;
        if(target instanceof RPGPlayer rpgPlayer && rpgPlayer.getGameMode() == GameMode.CREATIVE) return true;
        double distSq = entityCreature.getPosition().distanceSquared(target.getPosition());
        boolean distanceCheck = distance > -1 && distSq < distance * distance;
        boolean rangeCheck = distSq >= aiEntity.getFollowRange() * aiEntity.getFollowRange();
        return distanceCheck || rangeCheck;
    }

    /**
     *
     */
    @Override
    public void end() {
        entityCreature.getNavigator().setPathTo(null);
        MSLogger.debug("实体 {} 结束走向目标 {}", aiEntity.getDisplayNameOrType(), target.getUuid());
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
