package org.qiuhua.server.module.skill.trigger;

import org.qiuhua.server.base.skill.trigger.TriggerContext;

/**
 * 触发上下文分发回调，由 {@link TriggerBus} 提供。
 */
@FunctionalInterface
public interface TriggerDispatcher {

    /**
     * 分发一个触发上下文。
     *
     * @param type 触发类型
     * @param ctx  触发上下文
     */
    void dispatch(TriggerType type, TriggerContext ctx);
}