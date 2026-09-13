package org.qiuhua.server.arcartx.event.client;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class ClientMouseClickEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final int button;

    @Getter
    private final int action;

    /**
     *
     * @param rpgPlayer
     * @param button 0=左键 1=右键
     * @param action 0=按下 1=弹起
     */
    public ClientMouseClickEvent(RPGPlayer rpgPlayer, int button, int action) {
        this.player = rpgPlayer;
        this.button = button;
        this.action = action;
    }

}
