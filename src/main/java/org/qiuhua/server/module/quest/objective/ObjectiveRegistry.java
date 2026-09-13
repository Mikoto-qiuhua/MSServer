package org.qiuhua.server.module.quest.objective;

import net.minestom.server.event.Event;
import org.qiuhua.server.base.quest.objective.AbstractObjectiveCountable;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务目标注册表，负责按名称和事件类型管理目标实现。
 */
public final class ObjectiveRegistry {

    private static final Map<String, AbstractObjectiveCountable<? extends Event>> objectives = new LinkedHashMap<>();
    private static final Map<Class<? extends Event>, List<AbstractObjectiveCountable<? extends Event>>> eventIndex = new LinkedHashMap<>();

    private ObjectiveRegistry() {
    }

    /**
     * 注册任务目标。
     *
     * @param objective 目标实现
     */
    public static synchronized void register(AbstractObjectiveCountable<? extends Event> objective) {
        String name = objective.getName();
        if(name == null || name.isEmpty()) throw new IllegalArgumentException("任务目标名称不能为空");
        if(objectives.containsKey(name)) throw new IllegalArgumentException("任务目标重复注册: " + name);
        objectives.put(name, objective);
        eventIndex.computeIfAbsent(objective.getEventClass(), key -> new ArrayList<>()).add(objective);
        MSLogger.debug("注册任务目标 {}", name);
    }

    /**
     * 获取指定名称的任务目标。
     *
     * @param name 目标名称
     * @return 目标实现，不存在时返回 {@code null}
     */
    public static synchronized AbstractObjectiveCountable<? extends Event> get(String name) {
        return objectives.get(name);
    }

    /**
     * 获取指定事件类型对应的目标列表。
     *
     * @param eventClass 事件类型
     * @return 不可修改的目标列表
     */
    public static synchronized Collection<AbstractObjectiveCountable<? extends Event>> getByEvent(Class<? extends Event> eventClass) {
        return Collections.unmodifiableList(eventIndex.getOrDefault(eventClass, List.of()));
    }

    /**
     * 获取已注册目标数量。
     *
     * @return 目标数量
     */
    public static synchronized int size() {
        return objectives.size();
    }

}
