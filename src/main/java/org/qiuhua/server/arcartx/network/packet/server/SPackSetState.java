package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackSetState implements ServerPacket {
    @SerializedName(value="uuid")
    private final UUID uuid;

    @SerializedName(value="controller")
    private final String controller;

    @SerializedName(value="state")
    private final String state;

    @SerializedName(value="speed")
    private final double speed;

    @SerializedName(value="moveBreak")
    private final long moveBreak;

    @SerializedName(value="moveBreakFresh")
    private final boolean moveBreakFresh;

    public SPackSetState(UUID uuid, String controller, String state, double speed, long moveBreak, boolean moveBreakFresh) {
        this.uuid = uuid;
        this.controller = controller;
        this.state = state;
        this.speed = speed;
        this.moveBreak = moveBreak;
        this.moveBreakFresh = moveBreakFresh;
    }
}
