package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

import java.util.UUID;

public class SPackExtraModel implements ServerPacket {

    @SerializedName(value="target")
    private final UUID uuid;

    @SerializedName(value="locator")
    private final String locator;

    @SerializedName(value="remove")
    private final boolean remove;

    @SerializedName(value="modelID")
    private final String modelID;

    public SPackExtraModel(UUID uuid, String locator, boolean remove, String modelID) {
        this.uuid = uuid;
        this.locator = locator;
        this.remove = remove;
        this.modelID = modelID;
    }


}
