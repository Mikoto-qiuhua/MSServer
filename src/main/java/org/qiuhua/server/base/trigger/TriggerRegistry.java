package org.qiuhua.server.base.trigger;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.trigger.listener.TriggerListener;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class TriggerRegistry {

    /**
     * 全局触发器模板表，按触发类型和稳定 ID 分组，支持配置重载期间并发查找与更新。
     */
    private static final Map<TriggerType, Map<String, TriggerTemplate<?>>> trigger = new ConcurrentHashMap<>();

    /**
     * 注册或替换一个全局触发器模板。
     *
     * @param template 需要存储的触发器模板
     * @param <T> 触发回调接收的上下文类型
     */
    public static <T> void register(TriggerTemplate<T> template) {
        Map<String, TriggerTemplate<?>> map =
                trigger.computeIfAbsent(template.triggerType, ignored -> new ConcurrentHashMap<>());
        map.put(template.id, template);
    }

    /**
     * 按触发类型和模板 ID 查找全局触发器模板。
     *
     * @param triggerType 触发器类型
     * @param id 模板稳定 ID
     * @return 对应模板；未注册时返回 {@code null}
     */
    @Nullable
    public static TriggerTemplate<?> getTriggerTemplate(TriggerType triggerType, String id) {
        Map<String, TriggerTemplate<?>> map = trigger.get(triggerType);
        return map == null ? null : map.get(id);
    }

    /**
     * 移除指定的全局触发器模板；通常用于模块配置重载时清理旧注册。
     *
     * @param triggerType 触发器类型
     * @param id 模板稳定 ID
     */
    public static synchronized void unregister(TriggerType triggerType, String id) {
        Map<String, TriggerTemplate<?>> map = trigger.get(triggerType);
        if (map == null) return;
        map.remove(id);
        if (map.isEmpty()) trigger.remove(triggerType, map);
    }

    /**
     * 可注册到全局表或实体触发器档案中的回调模板。
     *
     * @param id 模板稳定 ID
     * @param triggerType 触发器类型
     * @param weight 同类型触发器的执行权重，越小越先执行
     * @param listener 触发时执行的回调
     * @param <T> 触发回调接收的上下文类型
     */
    public record TriggerTemplate<T>(
            String id,
            TriggerType triggerType,
            int weight,
            Consumer<T> listener
    ) {}







}
