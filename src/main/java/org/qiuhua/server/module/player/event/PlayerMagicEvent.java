package org.qiuhua.server.module.player.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class PlayerMagicEvent implements PlayerEvent, CancellableEvent {
    @Getter
    private final RPGPlayer player;

    @Setter @Getter
    private boolean cancelled = false;


    public PlayerMagicEvent(RPGPlayer player){
        this.player = player;
    }


    public static class Add extends PlayerMagicEvent {
        @Getter @Setter
        private double magic;
        public Add(RPGPlayer player, double magic){
            super(player);
            this.magic = magic;
        }
    }


    public static class Reduce extends PlayerMagicEvent {
        @Getter @Setter
        private double magic;
        public Reduce(RPGPlayer player, double magic){
            super(player);
            this.magic = magic;
        }
    }

    public static class Changed extends PlayerMagicEvent {

        @Getter
        private final double magic;
        @Getter
        private final double oldMagic;
        public Changed(RPGPlayer player, double magic, double oldMagic){
            super(player);
            this.magic = magic;
            this.oldMagic = oldMagic;
        }

    }

}
