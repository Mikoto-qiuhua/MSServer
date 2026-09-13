package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.Map;

public class SPackCardMessage implements ServerPacket {

    @SerializedName(value="id")
    private final String cardID;

    @SerializedName(value="data")
    private final Map<String, String> data;

    public SPackCardMessage(String cardID, Map<String, String> data) {
        this.cardID = cardID;
        this.data = data;
    }
}
