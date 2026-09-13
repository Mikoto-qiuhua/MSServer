package org.qiuhua.server.module.login.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class JoinServerEvent implements PlayerEvent, CancellableEvent {


    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    public JoinServerEvent(RPGPlayer rpgPlayer){
        this.player = rpgPlayer;
    }





}
