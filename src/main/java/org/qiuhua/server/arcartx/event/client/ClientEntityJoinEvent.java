package org.qiuhua.server.arcartx.event.client;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.UUID;

public class ClientEntityJoinEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;
    @Getter
    private final UUID entityUUID;

    public ClientEntityJoinEvent(RPGPlayer player, UUID entityUUID) {
        this.player = player;
        this.entityUUID = entityUUID;
    }



}
