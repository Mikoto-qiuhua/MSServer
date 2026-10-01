package org.qiuhua.server.module.quest;

import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务记录
 * 一个任务模版一个记录
 */
public class QuestRecord {

    @Getter
    private final String questId;

    /**
     * 这个任务的开始时间
     */
    @Getter @Setter
    private Long startTime = null;

    /**
     * 这个任务的结束时间
     */
    @Getter @Setter
    private Long endTime = null;

    /**
     * 这个任务的完成次数
     */
    @Getter @Setter
    private int completeCount = 0;

    /**
     * 条目数据
     */
    @Getter
    private final ConcurrentHashMap<String, Double> taskData = new ConcurrentHashMap<>();

    /**
     * 保存任务条目的运行状态。
     */
    @Getter
    private final ConcurrentHashMap<String, String> taskStatus = new ConcurrentHashMap<>();


    public QuestRecord(String questId){
        this.questId = questId;
    }


    /**
     * 获取任务的条目数据
     * @param taskId
     * @param id
     * @return
     */
    public Double getTaskGoal(String taskId, String id){
        return taskData.computeIfAbsent(taskId + "." + id, k -> 0.0);
    }


    /**
     * 设置任务的条目数据
     * @param taskId
     * @param id
     * @param amount
     */
    public void setTaskGoal(String taskId, String id, Double amount){
        String dataId = taskId + "." + id;
        taskData.put(dataId, amount);
        MSLogger.debug("任务 {} 的条目 {} 更新为 {}", questId, taskId + "." + id ,amount);
    }

    /**
     * 清空当前任务周期的全部条目运行数据。
     *
     * <p>该方法同时清空数值进度 {@code taskData} 和条目状态 {@code taskStatus}。
     * 仅应在放弃当前周期的进度时使用，例如接取新一轮任务前、任务重置、失败、取消或过期。
     * 不得用于数据库恢复或仅补齐缺失条目状态的场景，否则会丢失已保存的任务进度。</p>
     */
    public void clearTaskState(){
        taskData.clear();
        taskStatus.clear();
    }

    /**
     * 获取任务条目的运行状态。
     *
     * @param taskId 任务条目 ID
     * @return 条目状态；未初始化时返回 {@code null}
     */
    public String getTaskStatus(String taskId) {
        return taskStatus.get(taskId);
    }

    /**
     * 设置任务条目的运行状态。
     *
     * @param taskId 任务条目 ID
     * @param status 条目状态
     */
    public void setTaskStatus(String taskId, String status) {
        taskStatus.put(taskId, status);
    }

    /**
     * 批量导入持久化的数值进度，不触发运行时日志。
     *
     * @param data 已保存的条目进度
     */
    public void restoreTaskData(Map<String, Double> data) {
        taskData.clear();
        if(data != null) taskData.putAll(data);
    }

    /**
     * 批量导入持久化的条目状态，不重新计算依赖关系。
     *
     * @param data 已保存的条目状态
     */
    public void restoreTaskStatus(Map<String, String> data) {
        taskStatus.clear();
        if(data != null) taskStatus.putAll(data);
    }

    /**
     * 完整初始化当前任务模板的条目状态。
     *
     * <p>该方法只重建 {@code taskStatus}，不会清空 {@code taskData}。它适用于刚创建的
     * {@link QuestRecord}，或调用方已经明确确认整套条目状态需要重新建立的场景。对于新的
     * 任务周期，应优先调用 {@link #resetAndInitializeTasks(Collection)}，以同时清理旧进度。
     * 数据库恢复不得调用本方法，因为它会覆盖已保存的条目状态；恢复应调用
     * {@link #initializeMissingTasks(Collection)}。</p>
     *
     * @param tasks 当前任务模板的全部条目
     */
    public void initializeTasks(Collection<Task> tasks) {
        taskStatus.clear();
        tasks.forEach(task -> taskStatus.put(task.getTaskId(), task.getDepend().isEmpty() ? "ACTIVE" : "LOCKED"));
    }

    /**
     * 清空上一轮任务数据并创建新一轮条目状态。
     *
     * <p>该方法仅用于开始新的任务周期：普通任务首次或重复接取，以及玩家主动重置。
     * 它会先丢弃上一轮的所有数值进度和条目状态，再按照当前任务模板将无依赖条目设为
     * {@code ACTIVE}、有依赖条目设为 {@code LOCKED}。数据库恢复和地牢中已有进度的任务
     * 不得调用本方法。</p>
     *
     * @param tasks 当前任务模板的全部条目
     */
    public void resetAndInitializeTasks(Collection<Task> tasks) {
        clearTaskState();
        initializeTasks(tasks);
    }

    /**
     * 为持久化恢复的任务补齐缺失条目状态。
     *
     * <p>该方法不会覆盖已有状态或修改数值进度。只对状态映射中不存在的模板条目按默认规则补齐：
     * 无依赖条目为 {@code ACTIVE}，有依赖条目为 {@code LOCKED}。用于旧版本数据、部分损坏数据
     * 或任务模板新增条目后的恢复过程。</p>
     *
     * @param tasks 当前任务模板的全部条目
     */
    public void initializeMissingTasks(Collection<Task> tasks) {
        tasks.forEach(task -> taskStatus.putIfAbsent(task.getTaskId(), task.getDepend().isEmpty() ? "ACTIVE" : "LOCKED"));
    }

    /**
     * 判断任务条目是否已经激活。
     *
     * @param taskId 任务条目 ID
     * @return 已激活返回 {@code true}
     */
    public boolean isTaskActive(String taskId) {
        return "ACTIVE".equals(taskStatus.get(taskId));
    }

    /**
     * 判断任务条目是否已经完成。
     *
     * @param task 任务条目
     * @return 已完成返回 {@code true}
     */
    public boolean isTaskCompleted(Task task) {
        String status = taskStatus.get(task.getTaskId());
        return "COMPLETED".equals(status) || "ACTIVE".equals(status) && task.isCompleted(this);
    }

    /**
     * 将完成的条目标记为完成，并激活满足依赖的后续条目。
     *
     * @param task 已达到目标的任务条目
     */
    public boolean completeTask(Task task, Collection<Task> tasks) {
        if(!isTaskActive(task.getTaskId()) || !task.isCompleted(this)) return false;
        taskStatus.put(task.getTaskId(), "COMPLETED");
        tasks.forEach(next -> {
            if(!"LOCKED".equals(taskStatus.get(next.getTaskId()))) return;
            if(next.getDepend().stream().allMatch(dependId -> "COMPLETED".equals(taskStatus.get(dependId)))) {
                taskStatus.put(next.getTaskId(), "ACTIVE");
            }
        });
        return true;
    }

    /**
     * 判断指定任务集合中的必选条目是否全部完成。
     *
     * @param tasks 任务条目集合
     * @return 必选条目全部完成返回 {@code true}
     */
    public boolean isAllRequiredTasksCompleted(Collection<Task> tasks) {
        return tasks.stream().filter(Task::isRequired).allMatch(this::isTaskCompleted);
    }


}
