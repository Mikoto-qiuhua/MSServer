package org.qiuhua.server.arcartx.network.packet.client;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class CPackResourceLoaded implements ClientPacket {

    /**
     * 处理资源加载完成事件
     *
     * @param rpgPlayer 发送数据包的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        // 触发客户端资源加载完成事件
        MinecraftServer.getGlobalEventHandler().call(new ClientInitializedEvent.ResourceLoaded(rpgPlayer));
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
