package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.ArrayList;
import java.util.List;

public class CPackRequestPlaceholder implements ClientPacket {

    @SerializedName(value="placeholders")
    @Getter
    @Setter
    private List<String> placeholders = new ArrayList<>();

    /**
     * 处理数据包的核心业务逻辑，由子类实现
     *
     * @param rpgPlayer 发送数据包的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //MSLogger.warn("CPackRequestPlaceholder 数据包功能未实现");
    }
}
