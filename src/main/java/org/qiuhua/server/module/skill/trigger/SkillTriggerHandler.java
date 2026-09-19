package org.qiuhua.server.module.skill.trigger;

import org.qiuhua.server.base.skill.trigger.TriggerContext;
import org.qiuhua.server.base.skill.trigger.TriggerHandler;

/**
 * 配置技能触发句柄：把 {@link TriggerSkillData} 包装为统一的 {@link TriggerHandler}。
 * <p>周期类型沿用内部间隔逻辑，其余类型展开上下文执行。</p>
 */
public class SkillTriggerHandler implements TriggerHandler {

    private final TriggerSkillData data;

    public SkillTriggerHandler(TriggerSkillData data) {
        this.data = data;
    }

    @Override
    public void release(TriggerContext ctx) {
        if (data.getConfig().getTriggerType() == TriggerType.ON_TICK) {
            data.executeTick();
        } else {
            data.execute(ctx.getTrigger(), ctx.getTargets(), ctx.getEvent());
        }
    }
}