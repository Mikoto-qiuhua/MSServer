package org.qiuhua.server.module.monster.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.monster.entity.NPCEntity;
import org.qiuhua.server.module.player.RPGPlayer;

public class NPCInteractEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }


    @Getter
    private final NPCEntity npcEntity;

    public NPCInteractEvent(RPGPlayer rpgPlayer,  NPCEntity npcEntity){
        this.player = rpgPlayer;
        this.npcEntity = npcEntity;

    }



}
