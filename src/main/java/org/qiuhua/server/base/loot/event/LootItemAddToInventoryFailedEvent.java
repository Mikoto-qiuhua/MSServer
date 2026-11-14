package org.qiuhua.server.base.loot.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.List;

/**
 * 战利品无法全部添加到玩家背包时触发。
 */
public class LootItemAddToInventoryFailedEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;

    /**
     * 未能添加到背包的物品快照。
     */
    @Getter
    private final List<ItemStack> remainingItems;

    public LootItemAddToInventoryFailedEvent(RPGPlayer player, List<ItemStack> remainingItems) {
        this.player = player;
        this.remainingItems = List.copyOf(remainingItems);
        MSLogger.warn("LootItemAddToInventoryFailedEvent");
    }
}
