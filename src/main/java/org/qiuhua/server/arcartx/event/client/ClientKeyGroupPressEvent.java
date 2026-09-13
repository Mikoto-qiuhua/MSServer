package org.qiuhua.server.arcartx.event.client;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class ClientKeyGroupPressEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final String groupID;


    public ClientKeyGroupPressEvent(RPGPlayer rpgPlayer, String groupID){
        this.player = rpgPlayer;
        this.groupID = groupID;
    }



}
