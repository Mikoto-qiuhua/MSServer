package org.qiuhua.server.module.skill.trigger;

import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.base.skill.trigger.TriggerContext;
import org.qiuhua.server.base.skill.trigger.TriggerHandler;
import org.qiuhua.server.base.skill.trigger.TriggerHolder;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;

/**
 * 统一的触发器分发管线，替代原单体 {@code TriggerSkillListener}。
 * <p>启动时为枚举中的每个触发类型注册监听器；事件到来时由各类型的 {@link TriggerBinder} 构造
 * {@link TriggerContext}，这里再按 {@code caster} 是否实现 {@link TriggerHolder} 查找并执行其触发器。</p>
 */
public final class TriggerBus {

    private TriggerBus() {
    }

    /**
     * 注册所有触发类型的监听器。
     */
    public static void init() {
        for (TriggerType type : TriggerType.values()) {
            type.getBinder().register(EventListenerRegistry.NORMAL, TriggerBus::dispatch);
        }
    }

    /**
     * 分发触发上下文到持有者对应的触发器。
     *
     * @param type 触发类型
     * @param ctx  触发上下文
     */
    public static void dispatch(TriggerType type, TriggerContext ctx) {
        if (!(ctx.getCaster() instanceof TriggerHolder holder)) {
            return;
        }
        List<TriggerHandler> triggers = holder.getTriggers(type);
        for (TriggerHandler handler : triggers) {
            try {
                handler.release(ctx);
            } catch (Exception e) {
                MSLogger.error("触发器 {} 执行异常", e, type);
            }
        }
    }
}