package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.config.camera.CameraElement;

public class SPackCameraElement implements ServerPacket{

    @SerializedName(value="element")
    private final CameraElement element;

    public SPackCameraElement(CameraElement element) {
        this.element = element;
    }

}
