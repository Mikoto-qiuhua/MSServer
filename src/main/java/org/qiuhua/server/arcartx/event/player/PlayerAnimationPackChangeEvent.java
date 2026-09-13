package org.qiuhua.server.arcartx.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class PlayerAnimationPackChangeEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;


    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final String packId;

    public PlayerAnimationPackChangeEvent(RPGPlayer rpgPlayer, String packId){
        this.player = rpgPlayer;
        this.packId = packId;
    }
}
