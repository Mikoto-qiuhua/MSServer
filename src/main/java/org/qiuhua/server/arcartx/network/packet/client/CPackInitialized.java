package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.event.client.ClientEntityJoinEvent;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.HashSet;
import java.util.UUID;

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
            //客户端重新加载的情况
            //触发客户端重新加载事件
            MinecraftServer.getGlobalEventHandler().call(new ClientInitializedEvent.Reload(rpgPlayer));
        } else {
            //客户端首次初始化的情况
            //发送世界变更消息给客户端
            NetworkMessageSender.sendWorldChange(rpgPlayer, rpgPlayer.getInstance());
            for(UUID entityId : this.entities) {
                MinecraftServer.getGlobalEventHandler().call(new ClientEntityJoinEvent(rpgPlayer, entityId));
            }

            MinecraftServer.getGlobalEventHandler().call(new ClientInitializedEvent.End(rpgPlayer));
        }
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
