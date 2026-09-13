package org.qiuhua.server.module.skill.mechanics;

import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.module.skill.skills.SkillExecution;

public class DelayMechanic extends AbstractSkillMechanic {


    @Override
    protected boolean isSequenceControlMechanic() {
        return true;
    }

    @Override
    protected void executeSequenceControl(SkillExecution execution) {
        int delay = delayPlaceholder.get(execution.getMetadata(), null);

        // Delay 是顺序控制节点，不执行目标，只阻塞当前技能组的后续机制。
        //延迟为 0 或负数，不需要等待，直接继续
        if(delay <= 0){
            return;
        }
        //暂停整个技能流程
        //调用后，SkillExecution 会停止执行后续机制
        if (!execution.pause()) {
            return;
        }

        //创建延迟任务
        //任务会在 delayTicks 个 tick 后执行
        Task[] taskReference = new Task[1];
        Task task = execution.getMetadata().getCaster().scheduler().buildTask(() -> {
            execution.resume();
            execution.unregisterTask(taskReference[0]);
        }).delay(TaskSchedule.tick(delay)).schedule();
        taskReference[0] = task;

        //将延迟任务保存到 execution 中
        //这样如果技能被取消，可以同时取消这个延迟任务
        execution.registerTask(task);

    }


    /**
     * 当整个技能被取消时调用
     * 机制可以在此清理资源
     *
     * @param execution 技能执行实例
     */
    @Override
    public void onCancelled(SkillExecution execution) {

    }








}
