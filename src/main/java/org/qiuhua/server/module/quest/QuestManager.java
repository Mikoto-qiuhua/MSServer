package org.qiuhua.server.module.quest;


import net.minestom.server.MinecraftServer;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.module.quest.command.QuestCommand;
import org.qiuhua.server.module.quest.config.QuestTemplate;
import org.qiuhua.server.module.quest.objective.DestroyBlockObjective;
import org.qiuhua.server.module.quest.objective.EnterRegionObjective;
import org.qiuhua.server.module.quest.objective.GatherableDepletedObjective;
import org.qiuhua.server.module.quest.objective.KillMonsterObjective;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.config.QuestFileConfig;
import org.qiuhua.server.module.quest.database.QuestDataModule;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.database.event.DataLoadCompleteEvent;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuestManager {

    public static final Map<String, QuestTemplate> questTemplate = new HashMap<>();

    static {
        new DestroyBlockObjective();
        new EnterRegionObjective();
        new KillMonsterObjective();
        new GatherableDepletedObjective();
        MSLogger.info("任务目标加载 {} 个", AbstractObjectiveCountable.objectiveSize());
    }

    public static void init(){
        ConfigManager.loadConfig("quest", "quests", new QuestFileConfig());
        DatabaseManager.register(new QuestDataModule());
        new QuestCommand();
        EventListenerRegistry.MONITOR.addListener(DataLoadCompleteEvent.class, event -> {
            RPGPlayer player = event.getPlayer();
            questTemplate.values().forEach(template -> template.tryAutoReceive(player));
        });

        SchedulerManager.scheduleTimer(20L, 20L, ()->{
            MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(player -> {
                RPGPlayer rpgPlayer = (RPGPlayer) player;
                if(!rpgPlayer.isDataLoadingComplete()) return;
                rpgPlayer.getQuestMap().values().forEach(quest -> {
                    if(quest.isTimeout()){
                        MSLogger.debug(rpgPlayer, "任务 {} 过期", quest.getQuestTemplateId());
                        quest.expireQuest();
                    }
                });
            });
        });

    }

    /**
     * 让指定玩家接取一个任务
     * @param questId
     * @param rpgPlayer
     */
    public static boolean acceptQuest(String questId, RPGPlayer rpgPlayer){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return false;
        QuestTemplate questTemplate = QuestManager.questTemplate.get(questId);
        if(questTemplate == null) return false;
        return questTemplate.accept(rpgPlayer);
    }


    /**
     * 任务失败
     * @param questId
     * @param rpgPlayer
     * @return
     */
    public static void failQuest(String questId, RPGPlayer rpgPlayer){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
        Quest quest = rpgPlayer.getQuestMap().get(questId);
        if(quest == null) return;
        quest.failQuest();
    }

    /**
     * 取消任务
     * @param questId
     * @param rpgPlayer
     * @return
     */
    public static void cancelledQuest(String questId, RPGPlayer rpgPlayer){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
        Quest quest = rpgPlayer.getQuestMap().get(questId);
        if(quest == null) return;
        quest.cancelledQuest();
    }

    /**
     * 重置任务
     * @param questId
     * @param rpgPlayer
     * @return
     */
    public static void restartQuest(String questId, RPGPlayer rpgPlayer){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
        Quest quest = rpgPlayer.getQuestMap().get(questId);
        if(quest == null) return;
        quest.restartQuest();
    }

    /**
     * 直接完成一个任务
     * @param questId
     * @param rpgPlayer
     */
    public static void completeQuest(String questId, RPGPlayer rpgPlayer){
        //玩家登入且数据加载完成后才能执行
        if(!rpgPlayer.getLoginData().isLoginSuccessful() || !rpgPlayer.isDataLoadingComplete()) return;
        Quest quest = rpgPlayer.getQuestMap().get(questId);
        if(quest == null) return;
        quest.completeQuest();
    }


    /**
     * 获取任务信息
     * @param questId
     * @param rpgPlayer
     */
    public static List<String> getQuestInfo(String questId, RPGPlayer rpgPlayer){
        if(!rpgPlayer.isDataLoadingComplete()) return List.of();
        Quest quest = rpgPlayer.getQuestMap().get(questId);
        QuestRecord questRecord = rpgPlayer.getQuestRecordMap().get(questId);
        List<String> list = new ArrayList<>();

        list.add("==========任务 " + questId + " 信息==========");

        if(quest == null && questRecord == null){
            list.add("任务 " + questId + " 未拥有数据");
            return list;
        }

        if(quest == null){
            list.add("是否完成: 未接取");
        }else {
            list.add("是否完成: " + quest.isCompleted());
            QuestTemplate questTemplate = quest.getQuestTemplate();
            if(questTemplate != null){
                LocalDateTime localDateTime = questTemplate.getQuestControl().getEndTime();
                if(localDateTime != null){
                    list.add("过期时间: " + TimeUtils.format(localDateTime));
                }else {
                    list.add("过期时间: 无限制");
                }
            }
            if(questRecord.getStartTime() != null && questTemplate.getQuestControl().getTimeOut() != -1 && !quest.isCompleted()){
                LocalDateTime localDateTime = TimeUtils.ofTimestamp((questRecord.getStartTime() + (questTemplate.getQuestControl().getTimeOut() * 1000L)));
                list.add("超时时间: " + TimeUtils.format(localDateTime));
            }
        }

        list.add("开始时间: " + (questRecord.getStartTime() == null ? "0" : questRecord.getStartTime().toString()));
        list.add("结束时间: " + (questRecord.getEndTime() == null ? "0" : questRecord.getEndTime().toString()));
        list.add("完成次数: " + questRecord.getCompleteCount());
        list.add("条目数据: " + questRecord.getTaskData().toString());
        return list;
    }



}
