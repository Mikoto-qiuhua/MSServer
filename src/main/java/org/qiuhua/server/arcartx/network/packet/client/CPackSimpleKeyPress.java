package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.core.config.key.simple.SimpleKeyElement;
import org.qiuhua.server.arcartx.core.keybind.ArcartXKeyBindRegistry;
import org.qiuhua.server.arcartx.event.client.ClientSimpleKeyPressEvent;
import org.qiuhua.server.arcartx.event.client.ClientSimpleKeyReleaseEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class CPackSimpleKeyPress implements ClientPacket {

    /**
     * 按键ID
     */
    @SerializedName("name")
    @Getter
    @Setter
    private String name;

    /**
     * 按键状态（按下/释放）
     */
    @SerializedName("isDown")
    @Getter @Setter
    private boolean isDown;


    /**
     * 处理数据包的核心方法,由具体实现类实现
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //获取按键配置
        SimpleKeyElement simpleKeyElement = ArcartXKeyBindRegistry.simpleKeyBind.get(this.name);
        if(simpleKeyElement == null) return;
        //处理按键按下事件
        if(this.isDown) {
            //触发按键按下事件
            ClientSimpleKeyPressEvent clientSimpleKeyPressEvent = new ClientSimpleKeyPressEvent(rpgPlayer, this.name);
            MinecraftServer.getGlobalEventHandler().call(clientSimpleKeyPressEvent);
            if(clientSimpleKeyPressEvent.isCancelled()) return;
            //执行按键按下回调
            if(simpleKeyElement.getCallBack() != null) {
                simpleKeyElement.getCallBack().onPress(rpgPlayer);
            }
        } else {
            //触发按键释放事件
            ClientSimpleKeyReleaseEvent clientSimpleKeyReleaseEvent = new ClientSimpleKeyReleaseEvent(rpgPlayer, this.name);
            MinecraftServer.getGlobalEventHandler().call(clientSimpleKeyReleaseEvent);
            if(clientSimpleKeyReleaseEvent.isCancelled()) return;
            //执行按键释放回调
            if(simpleKeyElement.getCallBack() != null) {
                simpleKeyElement.getCallBack().onRelease(rpgPlayer);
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
