package org.qiuhua.server.arcartx.network.packet.server;

import com.google.gson.annotations.SerializedName;
import org.qiuhua.server.arcartx.core.config.animation.Controller;
import org.qiuhua.server.arcartx.core.controller.ControllerRegistry;

import java.util.HashMap;
import java.util.Map;

public class SPackController implements ServerPacket {
    @SerializedName(value="action_controller")
    private final Map<String, Controller> actionControllerData = new HashMap<>(ControllerRegistry.controllers);
}
