package org.qiuhua.server.module.player.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class PlayerAddExpEvent implements PlayerEvent, CancellableEvent {


    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;


    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final String levelId;

    @Getter
    @Setter
    private Integer exp;

    public PlayerAddExpEvent(RPGPlayer rpgPlayer, String levelId, int exp){
        this.player = rpgPlayer;
        this.levelId = levelId;
        this.exp = exp;
    }



}
