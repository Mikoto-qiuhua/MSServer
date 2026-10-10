package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.event.client.ClientEntityJoinEvent;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.arcartx.network.OutgoingPacketDispatcher;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.HashSet;
import java.util.Iterator;
import java.util.UUID;
import java.util.function.Consumer;

public class CPackInitialized implements ClientPacket {

    /**
     * 实体UUID集合
     * 客户端已加载的实体列表
     */
    @SerializedName("entity")
    @Getter @Setter
    private HashSet<UUID> entities = new HashSet<>();


    /**
     * 是否重新加载
     * true表示客户端重新加载,false表示首次初始化
     */
    @SerializedName("reload")
    @Getter @Setter
    private boolean reload;


    /**
     * 处理数据包的核心方法,由具体实现类实现
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        if (this.reload) {
            rpgPlayer.scheduleNextTick(entity ->
                    MinecraftServer.getGlobalEventHandler().call(
                            new ClientInitializedEvent.Reload((RPGPlayer) entity)));
        } else {
            OutgoingPacketDispatcher.submitInitialization(
                    rpgPlayer,
                    this::createInitializationSteps,
                    player -> MinecraftServer.getGlobalEventHandler().call(
                            new ClientInitializedEvent.End(player)));
        }
    }

    private Iterator<Consumer<RPGPlayer>> createInitializationSteps() {
        Iterator<UUID> entityIds = this.entities.iterator();
        return new Iterator<>() {
            private boolean worldChangePending = true;

            @Override
            public boolean hasNext() {
                return worldChangePending || entityIds.hasNext();
            }

            @Override
            public Consumer<RPGPlayer> next() {
                if (worldChangePending) {
                    worldChangePending = false;
                    return player -> NetworkMessageSender.sendWorldChange(player, player.getInstance());
                }
                UUID entityId = entityIds.next();
                return player -> MinecraftServer.getGlobalEventHandler().call(
                        new ClientEntityJoinEvent(player, entityId));
            }
        };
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
