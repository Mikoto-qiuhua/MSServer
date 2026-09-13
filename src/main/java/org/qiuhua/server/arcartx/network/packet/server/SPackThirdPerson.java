package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;

public class SPackThirdPerson implements ServerPacket {

    @SerializedName(value="thirdPerson")
    private final boolean thirdPerson;

    public SPackThirdPerson(boolean thirdPerson) {
        this.thirdPerson = thirdPerson;
    }
}
