package org.qiuhua.server.module.party.event;

import lombok.Getter;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.player.RPGPlayer;

public class PartyPostEvent implements PlayerEvent {

    @Getter
    private final RPGPlayer player;
    @Getter
    private final PartyData partyData;

    /**
     * 触发之后
     * @param player
     * @param partyData
     */
    public PartyPostEvent(RPGPlayer player, PartyData partyData){
        this.player = player;
        this.partyData = partyData;
    }

    public static class Join extends PartyPostEvent {
        public Join(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Leave extends PartyPostEvent {
        public Leave(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Invite extends PartyPostEvent {
        public Invite(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Refuse extends PartyPostEvent {
        public Refuse(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }

    public static class Disband extends PartyPostEvent{
        public Disband(RPGPlayer player, PartyData partyData) {
            super(player, partyData);
        }
    }


}