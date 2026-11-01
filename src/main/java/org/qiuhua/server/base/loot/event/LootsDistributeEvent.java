package org.qiuhua.server.base.loot.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.base.loot.loots.ILootResult;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.List;

public class LootsDistributeEvent implements PlayerEvent, CancellableEvent {

    @Setter
    private boolean cancelled = false;

    @Getter
    private final RPGPlayer player;

    @Getter
    private final List<ILootResult> lootResults;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    public LootsDistributeEvent(RPGPlayer player, List<ILootResult> lootResults) {
        this.player = player;
        this.lootResults = lootResults;
    }




}
