package org.qiuhua.server.arcartx.event.client;

import lombok.Getter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.UUID;

public class ClientEntityLeaveEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;

    @Getter
    private final UUID entityUUID;

    public ClientEntityLeaveEvent(RPGPlayer rpgPlayer, UUID entityUUID) {
        this.player = rpgPlayer;
        this.entityUUID = entityUUID;
    }



}