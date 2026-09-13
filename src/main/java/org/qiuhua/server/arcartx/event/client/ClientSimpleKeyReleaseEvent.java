package org.qiuhua.server.arcartx.event.client;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class ClientSimpleKeyReleaseEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final String keyName;

    public ClientSimpleKeyReleaseEvent(RPGPlayer rpgPlayer, String keyName){
        this.player = rpgPlayer;
        this.keyName = keyName;
    }
}
