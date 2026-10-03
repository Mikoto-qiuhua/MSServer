package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;


public class CPackClickSlot implements ClientPacket {

    @SerializedName(value="slotName")
    @Getter @Setter
    private String slotName = null;

    @SerializedName(value="buttonID")
    @Getter @Setter
    private int buttonID = 0;

    /**
     * 处理数据包的核心业务逻辑，由子类实现
     *
     * @param rpgPlayer 发送数据包的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //MSLogger.warn("CPackClickSlot 数据包功能未实现");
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
