package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.event.client.ClientEntityJoinEvent;
import org.qiuhua.server.arcartx.event.client.ClientEntityLeaveEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;

public class CPackEntityJoin implements ClientPacket {




    /**
     * 实体的UUID
     */
    @SerializedName("UUID")
    @Setter
    @Getter
    private UUID uuid;

    /**
     * 是否是加入事件（true=加入,false=离开）
     */
    @SerializedName("isJoin")
    @Setter
    @Getter
    private boolean isJoin;


    /**
     * 处理实体加入/离开事件
     * 2026/8/29 改为实体自身的updateNewViewer发送
     * @param rpgPlayer 发送数据包的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //根据isJoin值触发不同的事件
        if (this.isJoin) {
            //实体在客户端加入视野
            //玩家没初始化完成前不触发这个事件
            ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
            if(arcartXPlayer.isSentResource()){
                MinecraftServer.getGlobalEventHandler().call(new ClientEntityJoinEvent(rpgPlayer, this.uuid));
            }
        } else {
            //实体在客户端离开视野
            MinecraftServer.getGlobalEventHandler().call(new ClientEntityLeaveEvent(rpgPlayer, this.uuid));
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
