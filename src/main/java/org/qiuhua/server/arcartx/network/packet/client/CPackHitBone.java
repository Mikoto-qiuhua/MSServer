package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;

public class CPackHitBone implements ClientPacket {

    @SerializedName(value="uuid")
    @Getter @Setter
    private UUID uuid;

    @SerializedName(value="bone")
    @Getter @Setter
    private String bone;


    /**
     * 处理数据包的核心方法,由具体实现类实现
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //MSLogger.warn("CPackHitBone 数据包功能未实现");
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
