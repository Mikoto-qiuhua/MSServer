package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.core.config.key.group.KeyGroupElement;
import org.qiuhua.server.arcartx.core.keybind.ArcartXKeyBindRegistry;
import org.qiuhua.server.arcartx.event.client.ClientKeyGroupPressEvent;
import org.qiuhua.server.module.player.RPGPlayer;

public class CPackKeyGroupPress implements ClientPacket {


    /**
     * 按键组合名称
     */
    @SerializedName("group")
    @Setter @Getter
    private String group;



    /**
     * 处理数据包的核心方法,由具体实现类实现
     *
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        // 获取按键组合配置元素
        KeyGroupElement keyGroupElement = ArcartXKeyBindRegistry.keyGroupBind.get(this.group);
        //如果按键组合配置存在 就触发事件
        if (keyGroupElement != null) {
            ClientKeyGroupPressEvent clientKeyGroupPressEvent = new ClientKeyGroupPressEvent(rpgPlayer, this.group);
            MinecraftServer.getGlobalEventHandler().call(clientKeyGroupPressEvent);
            if(clientKeyGroupPressEvent.isCancelled()) return;
            if(keyGroupElement.getCallBack() != null){
                keyGroupElement.getCallBack().onPress(rpgPlayer);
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
