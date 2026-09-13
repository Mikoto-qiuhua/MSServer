package org.qiuhua.server.module.monster.listener;

import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import org.qiuhua.server.base.listener.AbstractListener;
import org.qiuhua.server.base.listener.EventListener;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.monster.entity.TrainingDummies;
import org.qiuhua.server.module.player.RPGPlayer;

public class TrainingDummiesListener extends AbstractListener {


    /**
     * 玩家潜行+右键交互了训练假人
     * 开始打桩
     * @param event
     */
    @EventListener(priority = EventPriority.MONITOR)
    private void onPlayerEntityInteractEvent(PlayerEntityInteractEvent event){
        if(event.getHand() != PlayerHand.MAIN) return;
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        if(event.getTarget() instanceof TrainingDummies trainingDummies){
            if(rpgPlayer.isSneaking() && trainingDummies.getTrainingPlayer() == null){
                trainingDummies.startTraining(rpgPlayer);
            }
        }
    }


    /**
     * 玩家攻击实体后记录伤害值
     * @param event
     */
//    @EventListener(priority = EventPriority.MONITOR)
//    private void onCombatDamageCalculateEndEvent(CombatDamageCalculateEvent.End event){
//        if(event.isCancelled()) return;
//        CombatData combatData = event.getCombatData();
//        if(combatData.getAttacker() instanceof RPGPlayer rpgPlayer && combatData.getDefender() instanceof TrainingDummies trainingDummies){
//            //如果是打桩模式有玩家 则只记录玩家的伤害
//            //如果打桩模式玩家为null 则记录全部伤害
//            if(trainingDummies.getTrainingPlayer() == null || trainingDummies.getTrainingPlayer() == rpgPlayer){
//                float damage = event.getDamage();
//                //累计伤害
//                float trainingDamageStatistics = trainingDummies.getTrainingDamageStatistics() + damage;
//                //最大伤害
//                float trainingDamageMax = trainingDummies.getTrainingDamageMax();
//                if(damage > trainingDamageMax){
//                    trainingDamageMax = damage;
//                }
//                trainingDummies.updateDamageStatistics(trainingDamageStatistics, trainingDamageMax);
//            }
//        }
//    }






}
