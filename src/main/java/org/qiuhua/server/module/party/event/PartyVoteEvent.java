package org.qiuhua.server.module.party.event;

import lombok.Getter;
import lombok.Setter;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.module.party.PartyData;
import org.qiuhua.server.module.party.PartyVoteSession;
import org.qiuhua.server.module.player.RPGPlayer;

public class PartyVoteEvent implements PlayerEvent{

    @Getter
    private final RPGPlayer player;

    @Getter
    private final PartyVoteSession partyVoteSession;


    @Getter
    public final PartyData partyData;

    public PartyVoteEvent(RPGPlayer player, PartyData partyData, PartyVoteSession partyVoteSession) {
        this.player = player;
        this.partyData = partyData;
        this.partyVoteSession = partyVoteSession;

    }

    public static class Start extends PartyVoteEvent {
        public Start(RPGPlayer player, PartyData partyData, PartyVoteSession partyVoteSession) {
            super(player, partyData, partyVoteSession);
        }
    }

    public static class End extends PartyVoteEvent {

        public End(RPGPlayer player, PartyData partyData, PartyVoteSession partyVoteSession) {
            super(player, partyData, partyVoteSession);
        }
    }

    public static class Vote extends PartyVoteEvent {

        @Getter @Setter
        private boolean vote;

        public Vote(RPGPlayer player, PartyData partyData, PartyVoteSession partyVoteSession, boolean vote) {
            super(player, partyData, partyVoteSession);
            this.vote = vote;
        }
    }




}
