package org.qiuhua.server.arcartx.event.player;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 客户端通道事件
 */
public class PlayerModelUpdateEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;


    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final String modelID;

    public PlayerModelUpdateEvent(RPGPlayer rpgPlayer, String modelID){
        this.player = rpgPlayer;
        this.modelID = modelID;
    }

}
