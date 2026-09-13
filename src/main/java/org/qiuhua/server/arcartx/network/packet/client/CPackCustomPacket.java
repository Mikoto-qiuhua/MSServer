package org.qiuhua.server.arcartx.network.packet.client;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.core.config.ui.type.UI;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.arcartx.event.client.ClientCustomPacketEvent;
import org.qiuhua.server.arcartx.util.collections.CallData;
import org.qiuhua.server.arcartx.util.collections.UICallBack;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.Collections;
import java.util.List;

public class CPackCustomPacket implements ClientPacket {

    /**
     * 数据包ID
     * 用于标识数据包类型
     */
    @SerializedName("id")
    @Getter @Setter
    private String id;

    /**
     * 数据内容
     * 数据包携带的数据列表
     */
    @SerializedName("data")
    @Getter @Setter
    private List<String> data;

    /**
     * 类型
     * 数据包类型（如"ui"表示UI相关）
     */
    @SerializedName("type")
    @Getter @Setter
    private String type;

    /**
     * 名称
     * 目标名称（如UI名称）
     */
    @SerializedName("name")
    @Getter @Setter
    private String name;

    /**
     * 处理数据包的核心方法
     * @param rpgPlayer 玩家对象
     */
    @Override
    public void handle(RPGPlayer rpgPlayer) {
        //id 为 null 则忽略
        if(id == null){
            return;
        }

        //如果 data 为 null，替换为空列表
        List<String> packetData = (data != null) ? data : Collections.emptyList();

        //判断是否为 UI 回调类型
        if("ui".equals(type) && name != null){
            //从注册表中获取对应的 UI
            UI ui = ArcartXUIRegistry.registeredUI.get(name);
            if(ui != null && ui.getCallbacks().containsKey(CallBackType.PACKET)){
                //获取该 UI 的 PACKET 类型回调列表
                List<UICallBack> callbacks = ui.getCallbacks().get(CallBackType.PACKET);
                if(callbacks != null){
                    //遍历执行每个回调
                    for(UICallBack callback : callbacks){
                        callback.call(new CallData(rpgPlayer, id, packetData));
                    }
                }

            }else{
                //UI 不存在或无 PACKET 回调，触发事件
                ClientCustomPacketEvent clientCustomPacketEvent = new ClientCustomPacketEvent(rpgPlayer, id, packetData);
                MinecraftServer.getGlobalEventHandler().call(clientCustomPacketEvent);
            }
        }else {
            ClientCustomPacketEvent clientCustomPacketEvent = new ClientCustomPacketEvent(rpgPlayer, id, packetData);
            MinecraftServer.getGlobalEventHandler().call(clientCustomPacketEvent);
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
