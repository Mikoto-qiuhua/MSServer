package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import net.minestom.server.entity.Entity;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;

public class CPackSizeUpdate implements ClientPacket {


    /**
     * 目标实体的UUID
     */
    @SerializedName("target")
    @Getter
    private final UUID target;

    /**
     * 构造函数
     *
     * @param target 目标实体UUID
     */
    public CPackSizeUpdate(UUID target) {
        this.target = target;
    }

    /**
     * 处理数据包
     * 同步指定实体的大小信息给客户端
     *
     * @param rpgPlayer 发送请求的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //MSLogger.warn("CPackSizeUpdate 数据包功能未实现");
    }

    /**
     * 判断数据包是否应在异步线程处理
     *
     * @return 始终返回false，表示应在主线程处理
     */
    @Override
    public boolean isAsync() {
        return false;
    }
}
