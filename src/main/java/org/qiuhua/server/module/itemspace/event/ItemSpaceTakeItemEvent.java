package org.qiuhua.server.module.itemspace.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.module.itemspace.ItemSpaceData;
import org.qiuhua.server.module.player.RPGPlayer;

public class ItemSpaceTakeItemEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;


    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final ItemSpaceData itemSpaceData;

    @Getter
    @Setter
    private int amount;

    @Getter
    @Setter
    private int slotId;

    @Getter
    private final ItemStack itemStack;

    public ItemSpaceTakeItemEvent(RPGPlayer rpgPlayer , ItemSpaceData itemSpaceData, int slotId, int amount, ItemStack itemStack){
        this.player = rpgPlayer;
        this.itemSpaceData = itemSpaceData;
        this.amount = amount;
        this.itemStack = itemStack;
        this.slotId = slotId;
    }



}
