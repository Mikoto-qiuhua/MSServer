package org.qiuhua.server.module.quest.config;

import lombok.Getter;
import net.minestom.server.MinecraftServer;
import org.graalvm.polyglot.Value;
import org.qiuhua.server.arcartx.core.config.waypoint.TrackData;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.*;
import org.qiuhua.server.module.quest.event.RPGPlayerQuestEvent;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

/**
 * 任务模版
 */
public class QuestTemplate {

    @Getter
    private final String questTemplateId;

    /**
     * 当前任务模版的任务条目
     */
    @Getter
    private final LinkedHashMap<String, Task> taskMap = new LinkedHashMap<>();

    /**
     * 管控数据
     */
    @Getter
    private final QuestControl questControl;

    /**
     * 各种情况下执行的脚本
     */
    @Getter
    private final Map<String, String> agentMap = new HashMap<>();

    /**
     * 追踪的配置
     */
    @Getter
    private TrackData trackData = null;

    /**
     * 当前任务模板声明的接取限制组。
     */
    @Getter
    private final List<QuestGroup> groups = new ArrayList<>();


    public QuestTemplate(String questTemplateId, YamlConfiguration config){
        this.questTemplateId = questTemplateId;

        ConfigurationSection controlSection = config.getConfigurationSection("Control");
        questControl = new QuestControl(controlSection);

        ConfigurationSection groupSection = config.getConfigurationSection("Groups");
        if(groupSection != null) {
            for(String groupId : groupSection.getKeys(false)) {
                try {
                    groups.add(new QuestGroup(groupId, groupSection.getConfigurationSection(groupId)));
                }catch(RuntimeException exception) {
                    MSLogger.warn("任务 {} 任务组 {} 加载失败,将跳过该任务组", questTemplateId, groupId);
                }
            }
        }


        //加载任务条目
        ConfigurationSection taskSection = config.getConfigurationSection("Task");
        if(taskSection == null || taskSection.getKeys(false).isEmpty()) {
            throw new IllegalArgumentException("任务 " + questTemplateId + " 缺少 Task 配置");
        }
        for(String taskId : taskSection.getKeys(false)){
            try {
                Task task = new Task(questTemplateId, taskId, taskSection.getConfigurationSection(taskId));
                taskMap.put(taskId, task);
            }catch(IllegalArgumentException exception){
                MSLogger.error("任务 {} 条目 {} 加载失败,将跳过该条目",exception , questTemplateId, taskId);
            }
        }
        if(taskMap.isEmpty()) {
            throw new IllegalArgumentException("任务 " + questTemplateId + " 没有可用的 Task 条目");
        }

        for(Task task : taskMap.values()) {
            for(String dependId : task.getDepend()) {
                if(dependId.equals(task.getTaskId()) || !taskMap.containsKey(dependId)) {
                    throw new IllegalArgumentException("任务 " + questTemplateId + " 条目 " + task.getTaskId() + " 字段 depend 无效: " + dependId);
                }
            }
        }
        for(Task task : taskMap.values()) {
            if(hasDependencyCycle(task.getTaskId(), new java.util.HashSet<>(), new java.util.HashSet<>())) {
                throw new IllegalArgumentException("任务 " + questTemplateId + " 条目 depend 存在循环依赖: " + task.getTaskId());
            }
        }

        ConfigurationSection agentSection = config.getConfigurationSection("Agent");
        if(agentSection != null) {
            for(String key : agentSection.getKeys(false)){
                String js = agentSection.getString(key);
                JavaScript.precompile(js);
                agentMap.put(key, js);
            }
        }

        ConfigurationSection trackSection = config.getConfigurationSection("Track");
        if (trackSection != null) {
            trackData = new TrackData(trackSection);
        }
    }

    private boolean hasDependencyCycle(String taskId, java.util.Set<String> visiting, java.util.Set<String> visited) {
        if(visited.contains(taskId)) return false;
        if(!visiting.add(taskId)) return true;
        for(String dependId : taskMap.get(taskId).getDepend()) {
            if(hasDependencyCycle(dependId, visiting, visited)) return true;
        }
        visiting.remove(taskId);
        visited.add(taskId);
        return false;
    }


    /**
     * 给指定玩家接取这个任务
     * @param rpgPlayer
     * @return
     */
    public boolean accept(RPGPlayer rpgPlayer){
        //检查玩家是否可以接取任务
        if(!isAccept(rpgPlayer)) return false;

        RPGPlayerQuestEvent rpgPlayerQuestEvent = new RPGPlayerQuestEvent.Accept(rpgPlayer, questTemplateId);
        MinecraftServer.getGlobalEventHandler().call(rpgPlayerQuestEvent);
        if(rpgPlayerQuestEvent.isCancelled()) return false;

        QuestRecord questRecord = rpgPlayer.getQuestRecordMap().computeIfAbsent(questTemplateId, k -> new QuestRecord(questTemplateId));
        Quest quest = new Quest(rpgPlayer, questTemplateId, questRecord);
        questRecord.setEndTime(null);
        questRecord.resetAndInitializeTasks(taskMap.values());
        rpgPlayer.getQuestMap().put(questTemplateId, quest);

        JavaScript.executeInline(agentMap.get("accepted"), Map.of("player", rpgPlayer), value -> null);

        MSLogger.debug(rpgPlayer, "成功接取 {} 任务", questTemplateId);
        return true;
    }

    /**
     * 玩家是否可以接取这个任务
     * @param rpgPlayer
     * @return
     */
    public boolean isAccept(RPGPlayer rpgPlayer){
        if(rpgPlayer.getPlayerState() != PlayerState.Ready) return false;
        //获取任务记录
        QuestRecord questRecord = rpgPlayer.getQuestRecordMap().get(questTemplateId);

        //检查是否有进行中的任务
        Quest quest = rpgPlayer.getQuestMap().get(questTemplateId);
        if (quest != null && !quest.isCompleted()) {
            MSLogger.debug(rpgPlayer, "无法接取任务 {},任务进行中", questTemplateId);
            return false;
        }

        if(questControl.isEndTime()){
            MSLogger.debug(rpgPlayer, "无法接取任务 {},任务已过期", questTemplateId);
            return false;
        }

        //检查完成次数上限
        int completedCount = questRecord == null ? 0 : questRecord.getCompleteCount();
        if (questControl.getRepeatComplete() != -1 && completedCount >= questControl.getRepeatComplete()) {
            MSLogger.debug(rpgPlayer, "无法接取任务 {},已超出可接取次数上限 {}/{}", questTemplateId, completedCount, questControl.getRepeatComplete());
            return false;
        }
        return isGroupAvailable(rpgPlayer);
    }

    /**
     * 在玩家登录成功后尝试自动接取当前任务。
     *
     * @param rpgPlayer 登录成功的玩家
     * @return 自动接取成功返回 {@code true}
     */
    public boolean tryAutoReceive(RPGPlayer rpgPlayer) {
        if(!questControl.isAutoReceive()) return false;
        String condition = agentMap.get("acceptCondition");
        if(condition != null && !condition.isEmpty()) {
            try {
                Boolean result = JavaScript.executeInline(condition, Map.of("player", rpgPlayer), Value::asBoolean);
                if(result == null || !result) return false;
            }catch(RuntimeException exception) {
                MSLogger.error("任务 {} 自动接取条件执行失败", exception, questTemplateId);
                return false;
            }
        }
        return accept(rpgPlayer);
    }

    /**
     * 判断玩家当前是否满足任务组接取限制。
     *
     * @param rpgPlayer 接取任务的玩家
     * @return 满足限制返回 {@code true}
     */
    public boolean isGroupAvailable(RPGPlayer rpgPlayer) {
        if(groups.isEmpty()) return true;
        for(QuestGroup group : groups) {
            int sameGroupActive = 0;
            for(Quest activeQuest : rpgPlayer.getQuestMap().values()) {
                QuestTemplate activeTemplate = activeQuest.getQuestTemplate();
                if(activeTemplate == null || activeQuest.getStatus() != Quest.Status.ACTIVE) continue;
                for(QuestGroup activeGroup : activeTemplate.getGroups()) {
                    if(group.getGroupId().equals(activeGroup.getGroupId())) sameGroupActive++;
                    if(group.conflictsWith(activeGroup)) {
                        MSLogger.debug(rpgPlayer, "无法接取任务 {},与进行中的任务组 {} 冲突", questTemplateId, activeGroup.getGroupId());
                        return false;
                    }
                }
            }
            if(group.getMaxActive() != -1 && sameGroupActive >= group.getMaxActive()) {
                MSLogger.debug(rpgPlayer, "无法接取任务 {},任务组 {} 已达到数量上限 {}/{}", questTemplateId, group.getGroupId(), sameGroupActive, group.getMaxActive());
                return false;
            }
        }
        return true;
    }


}
