package org.qiuhua.server.module.dungeon.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

public class DungeonEvent implements InstanceEvent, PlayerEvent, CancellableEvent {

    @Getter
    private final DungeonWorldInstance instance;

    @Setter
    private boolean cancelled = false;

    @Getter
    private final RPGPlayer player;


    @Override
    public boolean isCancelled() {
        return cancelled;
    }


    public DungeonEvent(DungeonWorldInstance instance, RPGPlayer player) {
        this.instance = instance;
        this.player = player;
    }

    public static class Create extends DungeonEvent {
        public Create(DungeonWorldInstance instance, RPGPlayer player) {
            super(instance, player);
        }
    }


    public static class Score extends DungeonEvent {
        @Getter @Setter
        private int score;

        public Score(DungeonWorldInstance instance, RPGPlayer player, int score) {
            super(instance, player);
            this.score = score;
        }
    }




}
