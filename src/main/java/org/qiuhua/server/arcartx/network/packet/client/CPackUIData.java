package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.arcartx.core.config.ui.type.UI;
import org.qiuhua.server.module.player.RPGPlayer;

public class CPackUIData implements ClientPacket {

    @SerializedName(value="data")
    @Getter
    @Setter
    private UI data = null;

    /**
     * 处理数据包的核心业务逻辑，由子类实现
     *
     * @param rpgPlayer 发送数据包的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //MSLogger.warn("CPackUIData 数据包功能未实现");
    }

    @Override
    public boolean isAsync() {
        return false;
    }
}
