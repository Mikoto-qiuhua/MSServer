package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import org.qiuhua.server.arcartx.core.config.ui.type.UI;

public class SPackScreen implements ServerPacket {

    /**
     * UI配置对象
     */
    @SerializedName("ui")
    private final UI ui;

    public SPackScreen(UI ui) {
        this.ui = ui;
    }
}
