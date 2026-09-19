package org.qiuhua.server.base.skill.trigger;

import lombok.Builder;
import lombok.Getter;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.Event;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 一次触发器事件的统一上下文快照。
 * <p>由各触发类型的监听器在事件发生时构造，供 {@link TriggerHandler#release(TriggerContext)} 消费。
 * {@code caster} 是触发器的持有者，触发分发时据此查找它的触发器集合。</p>
 */
@Getter
@Builder
public class TriggerContext {

    /**
     * 触发器持有者，即触发技能/遗物效果归属的实体。
     */
    private final Entity caster;

    /**
     * 外部触发实体；无外部触发实体时为 {@code null}。
     */
    @Nullable
    private final Entity trigger;

    /**
     * 初始目标列表。
     */
    @Builder.Default
    private final List<Entity> targets = List.of();

    /**
     * 触发位置，可为空。
     */
    @Nullable
    private final Pos pos;

    /**
     * 原始事件对象。
     */
    @Nullable
    private final Event event;
}