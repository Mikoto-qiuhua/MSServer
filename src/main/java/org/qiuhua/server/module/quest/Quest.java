package org.qiuhua.server.module.quest;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.config.QuestTemplate;
import org.qiuhua.server.module.quest.event.RPGPlayerQuestEvent;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 真正进行的具体任务
 */
public class Quest {

    private final RPGPlayer rpgPlayer;

    /**
     * 任务 ID（对应模板 ID）
     */
    @Getter
    private final String questTemplateId;

    /**
     * 是否为第一次接取
     */
    @Getter
    private final boolean newQuest;

    /**
     * 任务记录
     */
    @Getter
    private final QuestRecord questRecord;

    /**
     * 是否完成了任务
     */
    private final AtomicReference<Status> status = new AtomicReference<>(Status.ACTIVE);

    /**
     * 任务运行状态。
     */
    public enum Status {
        ACTIVE,
        COMPLETED,
        FAILED,
        CANCELLED,
        EXPIRED
    }


    public Quest(RPGPlayer rpgPlayer, String questTemplateId, QuestRecord questRecord) {
        this(rpgPlayer, questTemplateId, questRecord, false);
    }

    /**
     * 创建任务运行实例，并按需要保留已有记录的开始时间。
     *
     * @param rpgPlayer 任务所属玩家
     * @param questTemplateId 任务模板 ID
     * @param questRecord 任务记录
     * @param restoring 是否为数据库恢复；恢复时不覆盖开始时间
     */
    public Quest(RPGPlayer rpgPlayer, String questTemplateId, QuestRecord questRecord, boolean restoring) {
        this.rpgPlayer = rpgPlayer;
        this.questTemplateId = questTemplateId;
        this.questRecord = questRecord;
        newQuest = questRecord.getCompleteCount() == 0;
        if(!restoring) questRecord.setStartTime(System.currentTimeMillis());
    }

    /**
     * 获取任务运行状态。
     *
     * @return 当前任务状态
     */
    public Status getStatus() {
        return status.get();
    }

    /**
     * 判断任务是否已完成。
     *
     * @return 已完成返回 {@code true}
     */
    public boolean isCompleted() {
        return status.get() == Status.COMPLETED;
    }

    /**
     * 任务是否有效
     * 模版是否存在
     */
    public boolean isValid() {
        return QuestManager.questTemplate.containsKey(questTemplateId);
    }

    /**
     * 获取对应的任务模版
     * @return
     */
    @Nullable
    public QuestTemplate getQuestTemplate(){
        return QuestManager.questTemplate.get(questTemplateId);
    }

    /**
     * 获取所有任务条目
     * */
    public Collection<Task> getTasks() {
        if(!isValid()) return List.of();
        return getQuestTemplate().getTaskMap().values();
    }

    /**
     * 获取任务开始时间
     */
    @Nullable
    public Long getStartTime() {
        return questRecord.getStartTime();
    }


    /**
     * 任务是否超时
     */
    public boolean isTimeout() {
        if(getStatus() != Status.ACTIVE) return false;
        QuestTemplate questTemplate = getQuestTemplate();
        if(questTemplate == null) return true;
        return questTemplate.getQuestControl().istTimeOut(questRecord) || questTemplate.getQuestControl().isEndTime();
    }

    /**
     * 获取指定的任务条目
     * @param id
     * @return
     */
    @Nullable
    public Task getTask(String id){
        if(!isValid()) return null;
        return getQuestTemplate().getTaskMap().get(id);

    }

    /**
     * 直接完成任务
     * 会吧条目也都设置完成
     */
    public void completeQuest(){
        if(isCompleted()) return;
        getTasks().forEach(task -> {
            task.setCompletedSignature(questRecord);
            questRecord.setTaskStatus(task.getTaskId(), "COMPLETED");
            task.executeCompleteAgent(Map.of("player", rpgPlayer));
        });
        checkComplete();
    }

    /**
     * 检查任务是否完成
     * 会检查全部条目
     */
    public void checkComplete() {
        if(!isValid() || isCompleted() || getStatus() != Status.ACTIVE) return;
        for(Task task : getQuestTemplate().getTaskMap().values()){
            //有一个未完成就结束
            if(task.isRequired() && !questRecord.isTaskCompleted(task)){
                return;
            }
        }

        RPGPlayerQuestEvent rpgPlayerQuestEvent = new RPGPlayerQuestEvent.Complete(rpgPlayer, questTemplateId);
        MinecraftServer.getGlobalEventHandler().call(rpgPlayerQuestEvent);
        if(rpgPlayerQuestEvent.isCancelled()) return;
        if(!status.compareAndSet(Status.ACTIVE, Status.COMPLETED)) return;

        questRecord.setEndTime(System.currentTimeMillis());
        questRecord.setCompleteCount(questRecord.getCompleteCount() + 1);

        QuestTemplate questTemplate = getQuestTemplate();
        if(questTemplate != null){
            JavaScript.executeInline(questTemplate.getAgentMap().get("complete"), Map.of("player", rpgPlayer), value -> null);
        }
        rpgPlayer.getQuestMap().remove(questTemplateId, this);

        MSLogger.debug(rpgPlayer, "玩家 {} 成功完成任务 {}", questTemplateId);
    }

    /**
     * 放弃任务
     */
    public void failQuest() {
        if(getStatus() != Status.ACTIVE) return;


        RPGPlayerQuestEvent rpgPlayerQuestEvent = new RPGPlayerQuestEvent.Fail(rpgPlayer, questTemplateId);
        MinecraftServer.getGlobalEventHandler().call(rpgPlayerQuestEvent);
        if(rpgPlayerQuestEvent.isCancelled()) return;
        if(!status.compareAndSet(Status.ACTIVE, Status.FAILED)) return;

        questRecord.clearTaskState();
        questRecord.setStartTime(null);
        questRecord.setEndTime(null);
        rpgPlayer.getQuestMap().remove(questTemplateId);

        QuestTemplate questTemplate = getQuestTemplate();
        if(questTemplate != null){
            JavaScript.executeInline(questTemplate.getAgentMap().get("fail"), Map.of("player", rpgPlayer), value -> null);
        }

        MSLogger.debug(rpgPlayer, "任务 {} 失败", rpgPlayer.getUsername(), questTemplateId);
    }

    /**
     * 取消任务
     */
    public void cancelledQuest() {
        if(getStatus() != Status.ACTIVE) return;


        RPGPlayerQuestEvent rpgPlayerQuestEvent = new RPGPlayerQuestEvent.Cancelled(rpgPlayer, questTemplateId);
        MinecraftServer.getGlobalEventHandler().call(rpgPlayerQuestEvent);
        if(rpgPlayerQuestEvent.isCancelled()) return;
        if(!status.compareAndSet(Status.ACTIVE, Status.CANCELLED)) return;

        questRecord.clearTaskState();
        questRecord.setStartTime(null);
        questRecord.setEndTime(null);
        rpgPlayer.getQuestMap().remove(questTemplateId);

        QuestTemplate questTemplate = getQuestTemplate();
        if(questTemplate != null){
            JavaScript.executeInline(questTemplate.getAgentMap().get("cancelled"), Map.of("player", rpgPlayer), value -> null);
        }

        MSLogger.debug(rpgPlayer, "取消任务 {}", questTemplateId);
    }

    /**
     * 使任务因超时或模板结束时间到达而过期。
     */
    public void expireQuest() {
        if(getStatus() != Status.ACTIVE) return;
        if(!status.compareAndSet(Status.ACTIVE, Status.EXPIRED)) return;
        questRecord.clearTaskState();
        questRecord.setStartTime(null);
        questRecord.setEndTime(null);
        rpgPlayer.getQuestMap().remove(questTemplateId, this);
        QuestTemplate questTemplate = getQuestTemplate();
        if(questTemplate != null) {
            JavaScript.executeInline(questTemplate.getAgentMap().get("cancelled"), Map.of("player", rpgPlayer), value -> null);
        }
        MSLogger.debug(rpgPlayer, "任务 {} 已过期", questTemplateId);
    }


    /**
     * 重置任务
     */
    public void restartQuest(){
        if(getStatus() != Status.ACTIVE) return;


        RPGPlayerQuestEvent rpgPlayerQuestEvent = new RPGPlayerQuestEvent.Restart(rpgPlayer, questTemplateId);
        MinecraftServer.getGlobalEventHandler().call(rpgPlayerQuestEvent);
        if(rpgPlayerQuestEvent.isCancelled()) return;

        questRecord.setStartTime(System.currentTimeMillis());
        questRecord.setEndTime(null);
        status.set(Status.ACTIVE);
        questRecord.resetAndInitializeTasks(getTasks());

        QuestTemplate questTemplate = getQuestTemplate();
        if(questTemplate != null){
            JavaScript.executeInline(questTemplate.getAgentMap().get("restart"), Map.of("player", rpgPlayer), value -> null);
        }

        MSLogger.debug(rpgPlayer, "成功重置任务 {}", questTemplateId);
    }


}
