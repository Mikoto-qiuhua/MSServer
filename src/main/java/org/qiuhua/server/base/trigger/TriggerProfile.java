package org.qiuhua.server.base.trigger;


import java.util.EnumMap;
import java.util.Map;

public final class TriggerProfile {

    private final Map<TriggerType, TriggerChannel<?>> channels = new EnumMap<>(TriggerType.class);

    public TriggerProfile() {
        channels.put(TriggerType.SKILL_CAST_PRE, new TriggerChannel<>(TriggerType.SKILL_CAST_PRE));
        channels.put(TriggerType.SKILL_CAST_POST, new TriggerChannel<>(TriggerType.SKILL_CAST_POST));
        channels.put(TriggerType.DAMAGE_CALCULATE_START, new TriggerChannel<>(TriggerType.DAMAGE_CALCULATE_START));
        channels.put(TriggerType.DAMAGE_CALCULATE_END, new TriggerChannel<>(TriggerType.DAMAGE_CALCULATE_END));
        channels.put(TriggerType.DAMAGE_TAKEN_START, new TriggerChannel<>(TriggerType.DAMAGE_TAKEN_START));
        channels.put(TriggerType.DAMAGE_TAKEN_END, new TriggerChannel<>(TriggerType.DAMAGE_TAKEN_END));
        channels.put(TriggerType.ENCHANTMENT_LEVEL_CHANGE, new TriggerChannel<>(TriggerType.ENCHANTMENT_LEVEL_CHANGE));
        channels.put(TriggerType.ENTITY_SPAWN, new TriggerChannel<>(TriggerType.ENTITY_SPAWN));
        channels.put(TriggerType.ENTITY_TICK, new TriggerChannel<>(TriggerType.ENTITY_TICK));
        channels.put(TriggerType.ENTITY_DEATH, new TriggerChannel<>(TriggerType.ENTITY_DEATH));
        channels.put(TriggerType.ENTITY_KILL, new TriggerChannel<>(TriggerType.ENTITY_KILL));
    }

    @SuppressWarnings("unchecked")
    public <T> TriggerChannel<T> get(TriggerType type) {
        return (TriggerChannel<T>) channels.get(type);
    }

    public void register(TriggerRegistry.TriggerTemplate<?> template) {
        TriggerChannel<?> channel = channels.get(template.triggerType());
        if (channel == null) {
            throw new IllegalStateException("未定义的 TriggerChannels: " + template.triggerType());
        }
        doRegister(channel, template);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void doRegister(TriggerChannel channel, TriggerRegistry.TriggerTemplate<?> triggerTemplate) {
        channel.register(triggerTemplate.id(), triggerTemplate.listener(), triggerTemplate.weight());
    }

    public void unregister(TriggerRegistry.TriggerTemplate<?> template) {
        TriggerChannel<?> channel = channels.get(template.triggerType());
        if (channel == null) {
            throw new IllegalStateException("未定义的 TriggerChannels: " + template.triggerType());
        }
        channel.unregister(template.id());
    }


}
