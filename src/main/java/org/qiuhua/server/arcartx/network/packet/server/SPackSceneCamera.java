package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.config.camera.SceneCamera;

public class SPackSceneCamera implements ServerPacket {

    @SerializedName(value="scene")
    private final SceneCamera scene;

    public SPackSceneCamera(SceneCamera scene) {
        this.scene = scene;
    }
}
