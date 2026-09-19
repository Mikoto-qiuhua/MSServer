package org.qiuhua.server.module.relic;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.event.PlayerEquipEvent;

/**
 * 遗物效果管理器。
 * <p>启动时加载效果注册表并在装备变化时把玩家身上全部已装备物品的遗物效果聚合并绑定到
 * 玩家的 {@link org.qiuhua.server.module.skill.trigger.TriggerHandleSet}。
 * 聚合语义：跨全部装备物品按效果 id 汇总层数，每个唯一 id 仅注册一个
 * {@link RelicJsTriggerHandler}，层数随聚合结果更新，层数归零/不再装备即移除。</p>
 */
public final class RelicManager {

    /** 遗物效果注册表：效果 id → 定义。 */
    private static final Map<String, RelicDefinition> definitions = new HashMap<>();

    /** 每个玩家当前已绑定遗物效果句柄：玩家 UUID → 效果 id → 句柄。 */
    private static final Map<UUID, Map<String, RelicJsTriggerHandler>> handlersByPlayer = new HashMap<>();

    private RelicManager() {
    }

    /**
     * 初始化：加载注册表并监听装备变化。
     */
    public static void init() {
        reload();
        EventListenerRegistry.NORMAL.addListener(PlayerEquipEvent.Changed.class, event -> {
            if (event.getPlayer() instanceof RPGPlayer player) {
                rebind(player);
            }
        });
    }

    /**
     * 重载遗物效果配置。
     */
    public static void reload() {
        definitions.clear();
        definitions.putAll(RelicConfigLoader.load());
        MSLogger.info("加载遗物效果配置 {} 个", definitions.size());
    }

    /**
     * 获取全部已加载的遗物效果定义。
     *
     * @return 只读视角的效果注册表
     */
    public static Map<String, RelicDefinition> getDefinitions() {
        return Map.copyOf(definitions);
    }

    /**
     * 对一个玩家重新聚合全部已装备物品的遗物效果并更新其触发器集合。
     * <p>每个唯一效果 id 只在玩家身上注册 1 个句柄；已存在同 id 句柄仅更新层数，
     * 层数归零或该效果不再被装备即从触发器集合中移除。</p>
     *
     * @param player 玩家
     */
    public static void rebind(RPGPlayer player) {
        Map<String, Integer> aggregate = aggregate(player);
        Map<String, RelicJsTriggerHandler> handlers = handlersByPlayer.computeIfAbsent(player.getUuid(), ignored -> new HashMap<>());

        for (Map.Entry<String, Integer> entry : aggregate.entrySet()) {
            RelicDefinition definition = definitions.get(entry.getKey());
            if (definition == null) {
                continue;
            }
            RelicJsTriggerHandler handler = handlers.get(entry.getKey());
            if (handler == null) {
                handler = new RelicJsTriggerHandler(entry.getKey(), definition.getTriggerType(), definition.getSource());
                handlers.put(entry.getKey(), handler);
                player.getTriggerHandleSet().register(definition.getTriggerType(), handler);
            }
            handler.setStacks(entry.getValue());
        }

        Iterator<Map.Entry<String, RelicJsTriggerHandler>> iterator = handlers.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, RelicJsTriggerHandler> entry = iterator.next();
            String id = entry.getKey();
            if (aggregate.containsKey(id) && definitions.containsKey(id)) {
                continue;
            }
            RelicJsTriggerHandler handler = entry.getValue();
            player.getTriggerHandleSet().unregister(handler.getTriggerType(), handler);
            iterator.remove();
        }
    }

    /**
     * 聚合玩家全部装备槽位物品上的遗物效果层数。
     *
     * @param player 玩家
     * @return 效果 id → 层数
     */
    private static Map<String, Integer> aggregate(RPGPlayer player) {
        Map<String, Integer> aggregate = new HashMap<>();
        for (AbstractSlotData slot : player.getSlotDataMap().values()) {
            ItemStack itemStack = slot.getItemStack();
            if (itemStack.isAir()) {
                continue;
            }
            RelicEffectData data = RelicDataCodec.read(itemStack);
            if (data == null) {
                continue;
            }
            data.getEntries().forEach(entry -> aggregate.merge(entry.getId(), 1, Integer::sum));
        }
        return aggregate;
    }
}