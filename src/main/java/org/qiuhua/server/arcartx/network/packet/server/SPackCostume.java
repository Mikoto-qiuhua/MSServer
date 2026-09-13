package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;

import java.util.Map;
import java.util.UUID;

public class SPackCostume implements ServerPacket {

    @SerializedName("uuid")
    private final UUID target;

    @SerializedName("suit")
    private final String suit;

    @SerializedName("suitHide")
    private final boolean suitHide;

    @SerializedName("slots")
    private final Map<String, Slot> slots;


    public SPackCostume(UUID target, String suit, boolean suitHide, Map<String, Slot> slots) {
        this.target = target;
        this.suit = suit;
        this.suitHide = suitHide;
        this.slots = slots;
    }

    public static final class Slot {

        @SerializedName("model")
        private final String model;

        @SerializedName("hide")
        private final boolean hide;


        public Slot(String model, boolean hide) {
            this.model = model;
            this.hide = hide;
        }
    }
}
