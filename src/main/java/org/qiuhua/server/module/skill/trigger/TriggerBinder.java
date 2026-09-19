package org.qiuhua.server.module.skill.trigger;

import net.minestom.server.event.Event;
import net.minestom.server.event.EventNode;

/**
 * 触发类型的监听器绑定器。
 * <p>每种触发类型提交一个该实现，声明「监听哪类 Minestom 事件 + 如何构造 {@link TriggerContext}」，
 * 并在绑定方法的回调中把最终上下文交给分发器，从而让每种触发类型独立的注册监听器。</p>
 */
@FunctionalInterface
public interface TriggerBinder {

    /**
     * 在根事件节点下注册当前触发类型的监听器。
     *
     * @param root       根事件节点
     * @param dispatcher 上下文分发器，用于把构造好的上下文交给统一分发管线
     */
    void register(EventNode<Event> root, TriggerDispatcher dispatcher);
}