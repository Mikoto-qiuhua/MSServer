package org.qiuhua.server.module.player.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class PlayerLevelUpEvent implements PlayerEvent, CancellableEvent {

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
    private final Integer oldLevel;

    @Getter
    private final Integer newLevel;

    public PlayerLevelUpEvent(RPGPlayer rpgPlayer, String levelId, int oldLevel, int newLevel){
        this.player = rpgPlayer;
        this.levelId = levelId;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
    }

}
