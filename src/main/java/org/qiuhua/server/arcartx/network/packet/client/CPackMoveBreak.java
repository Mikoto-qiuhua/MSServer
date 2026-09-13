package org.qiuhua.server.arcartx.network.packet.client;

import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.event.client.ClientMoveBreakEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class CPackMoveBreak implements ClientPacket {

    /**
     * 处理数据包的核心方法,由具体实现类实现
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        MinecraftServer.getGlobalEventHandler().call(new ClientMoveBreakEvent(rpgPlayer));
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
