package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

public class CPackContainerClick implements ClientPacket {

    @SerializedName(value="slot")
    @Getter
    @Setter
    private int slot = 0;

    @SerializedName(value="clickType")
    @Getter @Setter
    private String clickType = null;

    /**
     * 处理数据包的核心业务逻辑，由子类实现
     *
     * @param rpgPlayer 发送数据包的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //MSLogger.warn("CPackContainerClick 数据包功能未实现");
    }

    /**
     * 是否异步执行
     * @return true表示异步执行
     */
    @Override
    public boolean isAsync() {
        return false;
    }
}
