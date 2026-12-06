package org.qiuhua.server.module.currency.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.world.instance.DungeonWorldInstance;

public class PlayerCurrencyEvent implements PlayerEvent, CancellableEvent {
    @Setter
    private boolean cancelled = false;

    @Getter
    private final RPGPlayer player;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final String currencyId;

    @Setter @Getter
    private long amount;

    public PlayerCurrencyEvent(RPGPlayer player, String currencyId, long amount) {
        this.player = player;
        this.currencyId = currencyId;
        this.amount = amount;
    }

    public static class Deposit extends PlayerCurrencyEvent {
        public Deposit(RPGPlayer player, String currencyId, long amount) {
            super(player, currencyId, amount);
        }
    }

    public static class Set extends PlayerCurrencyEvent {
        public Set(RPGPlayer player, String currencyId, long amount) {
            super(player, currencyId, amount);
        }
    }

    public static class Withdraw extends PlayerCurrencyEvent {
        public Withdraw(RPGPlayer player, String currencyId, long amount) {
            super(player, currencyId, amount);
        }
    }



}
