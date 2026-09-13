package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.core.config.key.client.ClientKeyElement;
import org.qiuhua.server.arcartx.core.keybind.ArcartXKeyBindRegistry;
import org.qiuhua.server.arcartx.event.client.ClientKeyPressEvent;
import org.qiuhua.server.arcartx.event.client.ClientKeyReleaseEvent;
import org.qiuhua.server.module.player.RPGPlayer;

/**
 * 客户端按键数据包
 * 处理客户端发送的按键按下/释放事件
 */
public class CPackClientKey implements ClientPacket {

    /**
     * 按键ID
     */
    @SerializedName("keyID")
    private String keyID;

    /**
     * 按键状态（按下/释放）
     */
    @SerializedName("isDown")
    private boolean isDown;



    /**
     * 处理数据包的核心方法,由具体实现类实现
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //获取按键配置
        ClientKeyElement clientKeyElement = ArcartXKeyBindRegistry.clientKeyBind.get(this.keyID);
        if(clientKeyElement == null) return;
        //处理按键按下事件
        if(this.isDown) {
            //触发按键按下事件
            ClientKeyPressEvent clientKeyPressEvent = new ClientKeyPressEvent(rpgPlayer, this.keyID);
            MinecraftServer.getGlobalEventHandler().call(clientKeyPressEvent);
            if(clientKeyPressEvent.isCancelled()) return;
            //执行按键按下回调
            if(clientKeyElement.getCallBack() != null) {
                clientKeyElement.getCallBack().onPress(rpgPlayer);
            }
        } else {
            //触发按键释放事件
            ClientKeyReleaseEvent clientKeyReleaseEvent = new ClientKeyReleaseEvent(rpgPlayer, this.keyID);
            MinecraftServer.getGlobalEventHandler().call(clientKeyReleaseEvent);
            if(clientKeyReleaseEvent.isCancelled()) return;
            //执行按键释放回调
            if(clientKeyElement.getCallBack() != null) {
                clientKeyElement.getCallBack().onRelease(rpgPlayer);
            }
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
