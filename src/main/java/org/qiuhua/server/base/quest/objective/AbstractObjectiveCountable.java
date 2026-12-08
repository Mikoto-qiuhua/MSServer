package org.qiuhua.server.base.quest.objective;

import net.minestom.server.event.Event;
import net.minestom.server.event.EventListener;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.quest.objective.ObjectiveRegistry;
import org.qiuhua.server.base.listener.EventPriority;
import org.qiuhua.server.module.quest.Quest;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.Task;
import org.qiuhua.server.module.quest.event.DungeonTaskUpdateEvent;
import org.qiuhua.server.module.quest.event.PlayerTaskUpdateEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Map;
import java.util.HashMap;
import java.util.Collection;
import java.util.function.BiFunction;

/**
 * 条目的处理
 */
public abstract class AbstractObjectiveCountable<E extends Event>{

    /**
     * 获取一个任务条目
     * @param name
     * @return
     */
    public static <T extends Event> AbstractObjectiveCountable<T> getObjective(String name) {
        return (AbstractObjectiveCountable<T>) ObjectiveRegistry.get(name);
    }

    public static Integer objectiveSize(){
        return ObjectiveRegistry.size();
    }


    /**
     * 条件判断函数
     */
    private final Map<String, BiFunction<Task, E, Boolean>> conditions = new HashMap<>();

    /**
     * 目标名称
     * @return
     */
    public abstract String getName();

    /**
     * 事件类型
     */
    public abstract Class<E> getEventClass();

    /**
     * false = 事件被取消也监听
     * true = 无视被取消的事件
     * @return
     */
    public abstract boolean ignoreCancelled();


    public AbstractObjectiveCountable(){
        EventListener<E> eventListener = EventListener.builder(getEventClass())
                .ignoreCancelled(ignoreCancelled())
                .handler(this::handleEvent)
                .build();

        EventListenerRegistry.getEventNode(getEventPriority()).addListener(eventListener);
        ObjectiveRegistry.register(this);
    }

    /**
     * 添加一个条件
     * @param name
     * @param condition
     */
    public void addCondition(String name, BiFunction<Task, E, Boolean> condition){
        conditions.put(name, condition);
    }

    /**
     * 检查所有条件是否满
     * @param task
     * @param event
     * @return
     */
    public boolean checkConditions(Task task, E event){
        for (Map.Entry<String, BiFunction<Task, E, Boolean>> entry : conditions.entrySet()) {
            String name = entry.getKey();
            BiFunction<Task, E, Boolean> condition = entry.getValue();

            //如果任务配置中没有这个条件跳过检查
            if(!task.getConditions().containsKey(name)){
                continue;
            }

            if(!condition.apply(task, event)){
                return false;
            }
        }
        return true;
    }


    /**
     * 当条目继续时（事件触发，条件满足，更新进度）
     * @param questRecord
     * @param task
     * @param event
     */
    public boolean onContinue(QuestRecord questRecord, Task task, E event) {
        Double target = task.getGoal("amount");
        if(target == null){
            MSLogger.warn("任务条目 {} 中未配置目标 amount", task.getTaskId());
            return false;
        }
        Double current = questRecord.getTaskGoal(task.getTaskId(), "amount");
        if(current < target){
            Double increment = getCount(questRecord, task, event);
            Double updated = current + increment;
            if(updated.equals(current)) return false;
            questRecord.setTaskGoal(task.getTaskId(), "amount", updated);
            return true;
        }
        return false;
    }

    /**
     * 处理玩家当前处于活动状态的任务。
     * @param player 任务所属玩家
     * @param event 触发目标的事件
     */
    protected void handlePlayerQuests(RPGPlayer player, E event) {
        if(player.getPlayerState() != PlayerState.Ready) return;
        player.getQuestMap().values().forEach(quest -> {
            if(quest.getStatus() != Quest.Status.ACTIVE) return;
            if(quest.getQuestTemplate() == null) return;
            QuestRecord record = quest.getQuestRecord();
            handleTasks(record, quest.getQuestTemplate().getTaskMap().values(), event, player, null, quest::checkComplete);
        });
    }

    /**
     * 处理指定任务记录中的目标条目，并在条目进度更新后发布事件。
     * @param questRecord 任务记录
     * @param tasks 任务条目集合
     * @param event 触发目标的事件
     * @param player 完成条目的玩家，地牢等非玩家事件可传入 {@code null}
     * @param completionHandler 条目完成后的处理器
     */
    protected void handleTasks(QuestRecord questRecord, Collection<Task> tasks, E event, RPGPlayer player, Runnable completionHandler) {
        handleTasks(questRecord, tasks, event, player, null, completionHandler);
    }

    /**
     * 处理指定任务记录中的目标条目，并发布对应运行容器的条目完成事件。
     *
     * @param questRecord 任务记录
     * @param tasks 任务条目集合
     * @param event 触发目标的事件
     * @param rpgPlayer 完成条目的玩家
     * @param dungeon 所属地牢；普通玩家任务传入 {@code null}
     * @param completionHandler 条目完成后的处理器
     */
    protected void handleTasks(QuestRecord questRecord, Collection<Task> tasks, E event, RPGPlayer rpgPlayer, DungeonWorldInstance dungeon, Runnable completionHandler) {
        tasks.forEach(task -> {
            if(task.getObjective() != this || !questRecord.isTaskActive(task.getTaskId()) || questRecord.isTaskCompleted(task) || !checkConditions(task, event)) return;
            if(onContinue(questRecord, task, event)) {
                if(dungeon == null) {
                    //暂时先不更新玩家HUD
//                    rpgPlayer.getQuestMap().values().stream().filter(activeQuest -> activeQuest.getQuestRecord() == questRecord)
//                            .findFirst().ifPresent(quest -> MinecraftServer.getGlobalEventHandler().call(new PlayerTaskUpdateEvent(rpgPlayer, quest, questRecord, task)));
                }else {
                    MinecraftServer.getGlobalEventHandler().call(new DungeonTaskUpdateEvent(dungeon, rpgPlayer, questRecord, task));
                }
            }
            if(questRecord.completeTask(task, tasks)) {
                Map<String, Object> data = new HashMap<>();
                data.put("player", rpgPlayer);
                if(dungeon != null){
                    data.put("world", dungeon);
                }
                task.executeCompleteAgent(data);
                completionHandler.run();
            }
        });
    }



    /**
     * 事件的处理
     * @param event
     */
    public abstract void handleEvent(E event);



    /**
     * 每次触发时增加的数量
     * @param questRecord
     * @param task
     * @param event
     * @return
     */
    public abstract Double getCount(QuestRecord questRecord, Task task, E event);

    /**
     * 获取监听器优先级 默认是只监听
     * @return
     */
    public EventPriority getEventPriority(){
        return EventPriority.MONITOR;
    }




}
