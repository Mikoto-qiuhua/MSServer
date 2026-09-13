package org.qiuhua.server.arcartx.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.arcartx.core.entity.data.PlayerModelVariant;
import org.qiuhua.server.module.player.RPGPlayer;

public class PlayerVariantChangeEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;


    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final PlayerModelVariant variant;

    public PlayerVariantChangeEvent(RPGPlayer rpgPlayer, PlayerModelVariant variant){
        this.player = rpgPlayer;
        this.variant = variant;
    }


}
