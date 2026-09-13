package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.event.client.ClientMouseClickEvent;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 客户端鼠标点击数据包
 */
public class CPacketMouseClick implements ClientPacket {
    /**
     * 0=左键 1=右键
     */
    @SerializedName(value="id")
    @Getter @Setter
    private int id;

    /**
     * 0=按下 1=弹起
     */
    @SerializedName(value="action")
    @Getter @Setter
    private int action;



    /**
     * 处理数据包的核心方法,由具体实现类实现
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        MinecraftServer.getGlobalEventHandler().call(new ClientMouseClickEvent(rpgPlayer, id, action));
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
