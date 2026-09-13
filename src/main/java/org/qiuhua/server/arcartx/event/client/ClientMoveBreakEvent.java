package org.qiuhua.server.arcartx.event.client;

import lombok.Getter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 客户端通道事件
 */
public class ClientMoveBreakEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;

    public ClientMoveBreakEvent(RPGPlayer rpgPlayer){
        this.player = rpgPlayer;
    }

}
