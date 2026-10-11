package org.qiuhua.server.module.quest;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.Main;
import org.qiuhua.server.arcartx.core.config.waypoint.TrackData;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.StringUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;
import org.qiuhua.server.utils.yaml.ConfigurationSection;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 单个条目数据
 */
public class Task {

    /**
     * 任务模版id
     */
    @Getter
    private final String questTemplateId;

    /**
     * 任务条目id
     */
    @Getter
    private final String taskId;

    /**
     * 目标
     */
    @Getter
    private final AbstractObjectiveCountable objective;

    /**
     * 目标名称
     */
    @Getter
    private final String objectiveName;

    /**
     * 条件
     */
    @Getter
    private final Map<String, String> conditions = new HashMap<>();

    /**
     * 目标
     */
    @Getter
    private final Map<String, Double> goals = new HashMap<>();

    /**
     * 目标描述
     */
    private final List<String> description;


    /**
     * 任务依赖
     * 这些任务处于完成状态时才可以继续这个任务条目
     */
    @Getter
    private final List<String> depend;

    /**
     * 追踪的配置
     */
    @Getter
    private TrackData trackData = null;

    /**
     * 是否是可选任务
     */
    @Getter
    private boolean optional;

    /**
     * 条目完成时执行的脚本。
     */
    @Getter
    private final String completeAgent;

    public Task(String questTemplateId, String taskId, ConfigurationSection config){
        this.questTemplateId = questTemplateId;
        this.taskId = taskId;
        description = config.getStringList("description");
        depend = config.getStringList("depend");
        objectiveName = config.getString("objective", "");
        optional = config.getBoolean("optional", false);
        ConfigurationSection agentSection = config.getConfigurationSection("agent");
        completeAgent = agentSection == null ? "" : agentSection.getString("complete", "");
        JavaScript.precompile(completeAgent);

        objective = AbstractObjectiveCountable.getObjective(objectiveName);
        if(objective == null) throw invalid("objective", "目标不存在: " + objectiveName);

        //处理条件
        ConfigurationSection conditionSection = config.getConfigurationSection("condition");
        if(conditionSection != null){
            conditionSection.toMap().forEach((key, value)->{
                conditions.put(key, String.valueOf(value));
            });
        }

        //处理目标
        ConfigurationSection goalSection = config.getConfigurationSection("goal");
        if(goalSection != null){
            goalSection.toMap().forEach((key, value)->{
                Double d = StringUtils.stringToDouble(String.valueOf(value));
                if(d == null || !Double.isFinite(d) || d <= 0) throw invalid("goal." + key, "目标值必须是有限正数");
                goals.put(key, d);
            });
        }

        if(!goals.containsKey("amount")) throw invalid("goal.amount", "缺少有限正数目标值");

        ConfigurationSection trackSection = config.getConfigurationSection("track");
        if (trackSection != null) {
            trackData = new TrackData(trackSection);
        }

    }

    private IllegalArgumentException invalid(String field, String reason) {
        return new IllegalArgumentException("任务 " + questTemplateId + " 条目 " + taskId + " 字段 " + field + " 无效: " + reason);
    }


    /**
     * 检查该条目是否已完成
     * @param questRecord
     * @return
     */
    public boolean isCompleted(QuestRecord questRecord){
        for(Map.Entry<String, Double> entry : goals.entrySet()){
            String key = entry.getKey();
            Double value = entry.getValue();
            Double current = questRecord.getTaskGoal(getTaskId(), key);
            if(value > current){
                return false;
            }
        }
        return true;
    }

    /**
     * 判断该条目是否必须完成后才能完成任务。
     *
     * @return 必选条目返回 {@code true}
     */
    public boolean isRequired() {
        return !optional;
    }

    /**
     * 执行条目首次完成时的奖励脚本。
     *
     * @param data js用的上下文
     */
    public void executeCompleteAgent(Map<String, Object> data) {
        if(completeAgent.isEmpty()) return;
        try {
            JavaScript.executeInline(completeAgent, data, value -> null);
        }catch(RuntimeException exception){
            MSLogger.error("任务条目 {} 完成 Agent 执行失败", exception, taskId);
        }
    }


    /**
     * 将条目设置为完成
     * @param questRecord
     */
    public void setCompletedSignature(QuestRecord questRecord) {
        for(Map.Entry<String, Double> entry : goals.entrySet()){
            String key = entry.getKey();
            Double value = entry.getValue();
            questRecord.setTaskGoal(taskId, key, value);
        }
    }

    private final DecimalFormat df = new DecimalFormat("#.##");

    /**
     * 获取条目描述
     * @param questRecord
     * @return
     */
    public List<String> getDescription(QuestRecord questRecord){
        List<String> list = new ArrayList<>(description);
        Map<String, String> map = new HashMap<>();
        goals.keySet().forEach(key -> {
            Double nowValue = questRecord.getTaskGoal(taskId, key);
            map.put("<" + key + ">", df.format(nowValue));
        });
        return StringUtils.replacePlaceholders(list, map);
    }

    /**
     * 获取指定的目标值
     * @param name
     * @return
     */
    @Nullable
    public Double getGoal(String name){
        return goals.get(name);
    }

}
