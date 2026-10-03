package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

/**
 * 客户端实体方块加入数据包
 * 当客户端请求加载某个位置的方块模型时发送此包
 */
public class CPackEntityBlockJoin implements ClientPacket {

    /**
     * 方块X坐标
     */
    @SerializedName("x")
    @Getter @Setter
    private int x;

    /**
     * 方块Y坐标
     */
    @SerializedName("y")
    @Getter @Setter
    private int y;

    /**
     * 方块Z坐标
     */
    @SerializedName("z")
    @Getter @Setter
    private int z;


    /**
     * 处理数据包
     * 检查指定位置的方块是否为自定义模型头颅，如果是则发送模型数据给客户端
     *
     * @param rpgPlayer 接收数据包的玩家
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //MSLogger.warn("CPackEntityBlockJoin 数据包功能未实现");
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
