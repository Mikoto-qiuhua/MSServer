package org.qiuhua.server.module.player.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.player.RPGPlayer;

public class PlayerEquipEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final AbstractSlotData slotData;

    @Getter
    @Setter
    private ItemStack itemStack;


    private PlayerEquipEvent(RPGPlayer rpgPlayer, AbstractSlotData slotData, ItemStack itemStack){
        this.player = rpgPlayer;
        this.slotData = slotData;
        this.itemStack = itemStack;
    }


    /**
     * 玩家拿取装备事件
     */
    public static class Take extends PlayerEquipEvent {
        public Take(RPGPlayer rpgPlayer, AbstractSlotData slotData, ItemStack itemStack) {
            super(rpgPlayer, slotData, itemStack);
        }
    }

    /**
     * 玩家放入装备事件
     */
    public static class Put extends PlayerEquipEvent {
        public Put(RPGPlayer rpgPlayer, AbstractSlotData slotData, ItemStack itemStack) {
            super(rpgPlayer, slotData, itemStack);
        }
    }


    /**
     * 槽位更新事件 只要更新之后就会触发这个
     */
    public static class Changed extends PlayerEquipEvent {
        public Changed(RPGPlayer rpgPlayer, AbstractSlotData slotData, ItemStack itemStack){
            super(rpgPlayer, slotData, itemStack);
        }

    }

}
