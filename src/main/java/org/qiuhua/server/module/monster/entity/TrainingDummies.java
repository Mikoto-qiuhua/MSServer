package org.qiuhua.server.module.monster.entity;

import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.Component;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.TaskSchedule;
import net.minestom.server.utils.TickUtils;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.entity.AbstractEntityCache;
import org.qiuhua.server.base.entity.cache.IEntityCache;
import org.qiuhua.server.base.entity.cache.TrainingDummiesCache;
import org.qiuhua.server.entity.display.TextDisplayEntity;
import org.qiuhua.server.base.entity.monster.AbstractMonsterEntity;
import org.qiuhua.server.module.combat.CombatData;
import org.qiuhua.server.module.combat.event.CombatDamageCalculateEvent;
import org.qiuhua.server.module.monster.config.MonsterConfig;
import org.qiuhua.server.module.monster.settings.TrainingDummySettings;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;


public class TrainingDummies extends AbstractMonsterEntity<TrainingDummySettings> implements IEntityCache {

    /**
     * 当前触发训练的玩家
     * 屏蔽来自其他玩家的伤害
     * 结束时应该为null
     */
    @Getter @Setter
    private RPGPlayer trainingPlayer;

    /**
     * 剩余的训练时间 单位是tick
     * 结束时应该为0
     */
    private int trainingTick = 0;

    /**
     * 打桩模式的伤害累计
     * 结束时应该为0
     */
    @Getter @Setter
    private float trainingDamageStatistics = 0.0f;

    /**
     * 训练模式的伤害最大值
     * 结束时应该为0
     */
    @Getter @Setter
    private float trainingDamageMax = 0.0f;

    /**
     * 顶部的全息文字
     * 默认情况显示 -> 潜行+右键开始打桩 -> 30s
     * 当激活打桩后显示 -> 玩家名称 -> 剩余秒数s
     */
    private final TextDisplayEntity topText0;

    /**
     * 右侧的全息文字
     * 常驻显示，打桩开始和结束时重置
     * 最高伤害: 最高伤害值 | 累计伤害: 累计伤害值
     */
    private final TextDisplayEntity topText1;


    public TrainingDummies(UUID uuid, String monsterId, MonsterConfig monsterConfig) {
        super(TrainingDummySettings.class, EntityType.MANNEQUIN, uuid, monsterId, monsterConfig);
        //关闭实体碰撞
        collidesWithEntities = false;
        topText0 = new TextDisplayEntity("潜行+右键开始打桩 -> " + settings.getDuration() + "s");
        topText1 = new TextDisplayEntity("最高伤害: 0 | 累计伤害: 0");


    }

    public TrainingDummies(String monsterId, MonsterConfig monsterConfig) {
        this(UUID.randomUUID(), monsterId, monsterConfig);
        //关闭实体碰撞
        collidesWithEntities = false;
    }


    /**
     * 立即更新一次伤害统计
     */
    public void updateDamageStatistics(float trainingDamageStatistics, float trainingDamageMax){
        this.trainingDamageStatistics = trainingDamageStatistics;
        this.trainingDamageMax = trainingDamageMax;
        topText1.setText("最高伤害: " + trainingDamageMax + " | 累计伤害: " + trainingDamageStatistics);
    }

    /**
     * 指定玩家开始打桩模式
     * @param rpgPlayer
     */
    public void startTraining(RPGPlayer rpgPlayer){
        endTraining();
        MSLogger.debug(rpgPlayer,"激活训练假人");
        trainingPlayer = rpgPlayer;
        updateDamageStatistics(0, 0);
        //处理倒计时标题
        String title;
        String subtitle;
        String[] startCountdownTimeTitle = settings.getCountdownTitle().split("\\|");
        if(startCountdownTimeTitle.length == 2){
            title = startCountdownTimeTitle[0];
            subtitle = startCountdownTimeTitle[1];
        }else {
            title = settings.getCountdownTitle();
            subtitle = "";
        }
        int startCountdown = settings.getStartCountdown();
        for(int i = 0; i <= startCountdown; i++){
            int time = startCountdown - i;
            String a = title.replaceAll("<time>", String.valueOf(time));
            String b = subtitle.replaceAll("<time>", String.valueOf(time));
            if(i == 0){
                rpgPlayer.showTitle(Component.text(a), Component.text(b), 0, 30, 0);
                topText0.setText(String.valueOf(time));
            }else if (i == startCountdown){
                scheduler().buildTask(()->{
                    if(rpgPlayer.isOnline()){
                        rpgPlayer.showTitle(Component.text(settings.getStartTitle()), Component.text(""), 0, 10, 5);
                        trainingTick = TickUtils.fromDuration(Duration.ofSeconds(settings.getDuration()));
                        updateDamageStatistics(0, 0);
                        topText0.setText(rpgPlayer.getUsername() + "-> " + settings.getDuration() + "s");
                        MSLogger.debug(rpgPlayer,"激活训练假人开始 -> {}tick", trainingTick);
                    }else {
                        endTraining();
                    }
                }).delay(TaskSchedule.seconds(i)).schedule();
            }else {
                scheduler().buildTask(()->{
                    if(rpgPlayer.isOnline()){
                        rpgPlayer.showTitle(Component.text(a), Component.text(b), 0, 30, 0);
                        topText0.setText(String.valueOf(time));
                    }else {
                        endTraining();
                    }
                }).delay(TaskSchedule.seconds(i)).schedule();
            }
        }
    }


    /**
     * 结束打桩模式
     * 将统计清空
     */
    public void endTraining(){
        if(trainingPlayer != null){
            MSLogger.debug(trainingPlayer,"训练假人打桩结束 累计伤害{} | 最大伤害{}", trainingDamageStatistics, trainingDamageMax);
            String title;
            String subtitle;
            String[] titleSplit = settings.getStatsTitle().replaceAll("<damageMax>", String.valueOf(trainingDamageMax)).replaceAll("<damage>", String.valueOf(trainingDamageStatistics)).split("\\|");
            if(titleSplit.length == 2){
                title = titleSplit[0];
                subtitle = titleSplit[1];
            }else {
                title = titleSplit[0];
                subtitle = "";
            }
            trainingPlayer.showTitle(Component.text(title), Component.text(subtitle), 10, 60, 10);
            trainingPlayer = null;
        }
        trainingTick = 0;
        topText0.setText("潜行+右键开始打桩 -> " + settings.getDuration() + "s");
        updateDamageStatistics(0, 0);
    }


    /**
     * 挂载训练假人，并在主体及模型就绪后生成两条悬浮文字。
     *
     * @param instance 目标世界实例
     * @param spawnPosition 假人生成位置
     * @return 假人、模型和悬浮文字全部完成生成后的异步结果
     */
    @Override
    public @NotNull CompletableFuture<Void> setInstance(@NotNull Instance instance, @NotNull Pos spawnPosition) {
        return super.setInstance(instance, spawnPosition).thenCompose(ignored ->
                CompletableFuture.allOf(
                topText0.setInstance(instance, spawnPosition.add(0, 2.2, 0).withPitch(0)),
                topText1.setInstance(instance, spawnPosition.add(0, 2.5, 0).withPitch(0))
                )
        );
    }

    @Override
    public void remove(){
        super.remove();
        topText0.remove();
        topText1.remove();
    }


    /**
     * 这里要重写update去 减少倒计时
     * @param time
     */
    @Override
    public void update(long time){
        super.update(time);
        //如果打桩模式在运行
        if(trainingPlayer != null && trainingTick > 0){
            if(!trainingPlayer.isOnline()){
                endTraining();
            }
            //减少时间
            trainingTick--;
            //计算剩余秒数并更新
            //每20tick更新一次
            if(trainingTick % 20 == 0){
                int a = trainingTick/20;
                topText0.setText(trainingPlayer.getUsername() + " -> " + a + "s");
            }
            if(trainingTick <= 0){
                endTraining();
            }
        }
    }


    /**
     * 重写受伤 这里搜索后需要统计伤害
     * @param damage
     * @return
     */
    @Override
    public boolean damage(Damage damage) {
        if(super.damage(damage)){
            if(damage instanceof CombatData combatData && combatData.getAttacker() == trainingPlayer){
                float d = combatData.getAmount();
                //累计伤害
                trainingDamageStatistics += d;
                //最大伤害
                if(d > trainingDamageMax){
                    trainingDamageMax = d;
                }
                updateDamageStatistics(trainingDamageStatistics, trainingDamageMax);
            }
            return true;
        }
        return false;
    }

    /**
     * 获取实体缓存的对象
     *
     * @return
     */
    @Override
    public AbstractEntityCache getEntityCache() {
        return new TrainingDummiesCache(this);
    }
}
