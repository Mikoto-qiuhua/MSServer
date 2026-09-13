package org.qiuhua.server.module.skill.mechanics;


import net.minestom.server.event.Event;
import net.minestom.server.event.trait.CancellableEvent;
import org.qiuhua.server.base.skill.AbstractSkillMechanic;
import org.qiuhua.server.module.skill.skills.SkillExecution;
import org.qiuhua.server.utils.logger.MSLogger;

public class CancelEventMechanic extends AbstractSkillMechanic {

    @Override
    protected boolean isSequenceControlMechanic() {
        return true;
    }


    /**
     * 这里获取技能数据的事件 尝试取消
     * @param execution 技能执行实例
     */
    @Override
    protected void executeSequenceControl(SkillExecution execution) {
        Event event = execution.getMetadata().getEvent();
        if(event instanceof CancellableEvent cancellableEvent){
            cancellableEvent.setCancelled(true);
        }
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
