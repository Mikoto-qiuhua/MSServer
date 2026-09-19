package org.qiuhua.server.base.skill.trigger;

/**
 * 触发器处理句柄。
 * <p>无论来源是配置技能还是遗物脚本，都实现该接口并挂到对应的触发器持有者上，
 * 由统一分发管线按触发类型调用。</p>
 */
@FunctionalInterface
public interface TriggerHandler {

    /**
     * 释放/执行该触发器。
     *
     * @param ctx 触发上下文
     */
    void release(TriggerContext ctx);
}