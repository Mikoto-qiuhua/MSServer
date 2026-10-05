package org.qiuhua.server.base.trigger;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.trigger.listener.TriggerListener;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class TriggerRegistry {

    private static final Map<TriggerType, Map<String, TriggerTemplate<?>>> trigger = new HashMap<>();

    static {
        new TriggerListener();
    }

    public static <T> void register(TriggerTemplate<T> template) {
        Map<String, TriggerTemplate<?>> map = trigger.computeIfAbsent(template.triggerType, k -> new HashMap<>());
        map.put(template.id, template);
    }

    @Nullable
    public static TriggerTemplate<?> getTriggerTemplate(TriggerType triggerType, String id) {
        Map<String, TriggerTemplate<?>> map = trigger.computeIfAbsent(triggerType, k -> new HashMap<>());
        return map.get(id);
    }

    public record TriggerTemplate<T>(
            String id,
            TriggerType triggerType,
            int weight,
            Consumer<T> listener
    ) {}
}
