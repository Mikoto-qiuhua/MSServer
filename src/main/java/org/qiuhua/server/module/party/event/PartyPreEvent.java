package org.qiuhua.server.module.party.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.player.RPGPlayer;

public class PartyPreEvent implements PlayerEvent, CancellableEvent {

    @Getter
    private final RPGPlayer player;

    @Setter
    private boolean cancelled = false;

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Getter
    private final PartyData partyData;

    /**
     * 触发之前
     * @param player
     * @param partyData
     */
    public PartyPreEvent(RPGPlayer player, PartyData partyData){
        this.player = player;
        this.partyData = partyData;
    }

    public static class Join extends PartyPreEvent {
        public Join(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Leave extends PartyPreEvent {
        public Leave(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Invite extends PartyPreEvent {
        public Invite(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Refuse extends PartyPreEvent {
        public Refuse(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Disband extends PartyPreEvent{
        public Disband(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }




}