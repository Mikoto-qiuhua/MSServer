package org.qiuhua.server.module.skill.trigger;

import org.qiuhua.server.base.skill.trigger.TriggerHandler;
import org.qiuhua.server.base.skill.trigger.TriggerHolder;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 触发器集合的通用实现。
 * <p>内部按 {@link TriggerType} 分组保存 {@link TriggerHandler}，
 * 供实现 {@link TriggerHolder} 的实体持有，作为配置技能与遗物效果共同的挂载点。</p>
 */
public class TriggerHandleSet implements TriggerHolder {

    private final Map<TriggerType, List<TriggerHandler>> handlers = new EnumMap<>(TriggerType.class);

    /**
     * 注册一个触发句柄。
     *
     * @param type    触发类型
     * @param handler 触发句柄
     */
    public void register(TriggerType type, TriggerHandler handler) {
        handlers.computeIfAbsent(type, key -> new ArrayList<>()).add(handler);
    }

    /**
     * 注销一个触发句柄。
     *
     * @param type    触发类型
     * @param handler 触发句柄
     */
    public void unregister(TriggerType type, TriggerHandler handler) {
        List<TriggerHandler> list = handlers.get(type);
        if (list == null) {
            return;
        }
        list.remove(handler);
        if (list.isEmpty()) {
            handlers.remove(type);
        }
    }

    /**
     * 清空指定触发类型下的全部句柄。
     *
     * @param type 触发类型
     */
    public void clear(TriggerType type) {
        handlers.remove(type);
    }

    @Override
    public List<TriggerHandler> getTriggers(TriggerType type) {
        return handlers.getOrDefault(type, List.of());
    }
}