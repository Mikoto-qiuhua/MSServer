package org.qiuhua.server.module.relic;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Source;
import org.graalvm.polyglot.Value;
import org.jetbrains.annotations.NotNull;
import org.qiuhua.server.base.skill.trigger.TriggerContext;
import org.qiuhua.server.base.skill.trigger.TriggerHandler;
import org.qiuhua.server.module.skill.trigger.TriggerType;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.script.JavaScript;

/**
 * 遗物效果触发句柄。
 * <p>把预编译的行内 JS 匿名函数包装为 {@link TriggerHandler}。触发时按展开式签名调用：
 * {@code function(holder, trigger, targets, stacks, event)}，其中 {@code stacks} 为当前玩家
 * 全部已装备物品聚合出的该效果层数。</p>
 */
public class RelicJsTriggerHandler implements TriggerHandler {

    private final String id;

    private final TriggerType triggerType;

    private final Source source;

    /** 当前聚合层数（跨全部装备物品按效果 id 汇总）。 */
    private volatile int stacks;

    public RelicJsTriggerHandler(@NotNull String id, @NotNull TriggerType triggerType, @NotNull Source source) {
        this.id = id;
        this.triggerType = triggerType;
        this.source = source;
    }

    public TriggerType getTriggerType() {
        return triggerType;
    }

    public void setStacks(int stacks) {
        this.stacks = stacks;
    }

    @Override
    public void release(TriggerContext ctx) {
        if (ctx.getCaster() == null) {
            return;
        }
        try (Context context = JavaScript.createContext(null)) {
            Value fn = context.eval(source);
            fn.execute(ctx.getCaster(), ctx.getTrigger(), ctx.getTargets(), stacks, ctx.getEvent());
        } catch (Exception exception) {
            MSLogger.error("遗物效果 {} 执行异常", exception, id);
        }
    }
}