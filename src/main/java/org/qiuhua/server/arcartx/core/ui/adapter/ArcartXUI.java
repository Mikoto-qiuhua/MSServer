package org.qiuhua.server.arcartx.core.ui.adapter;

import net.minestom.server.entity.Player;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.arcartx.util.collections.CallBack;
import org.qiuhua.server.arcartx.util.collections.UICallBack;
import org.qiuhua.server.module.player.RPGPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface ArcartXUI {

    Map<CallBackType, List<UICallBack>> getCallbacks();

    String getId();

    /**
     * 注册回调函数
     * @param type 回调类型
     * @param callBack 回调函数
     */
    default void registerCallBack(CallBackType type, UICallBack callBack) {

        // 如果该回调类型还没有列表,创建一个新的列表
        if(!getCallbacks().containsKey(type)) {
            getCallbacks().put(type, new ArrayList<>());
        }

        //获取对应类型的回调列表并添加回调函数
        List<UICallBack> list = getCallbacks().get(type);
        list.add(callBack);
    }

    /**
     * 打开UI给指定玩家
     * @param rpgPlayer 玩家对象
     */
    default void open(RPGPlayer rpgPlayer) {
        //发送打开UI的网络消息
        NetworkMessageSender.sendOpenUI(rpgPlayer, getId());
    }


    /**
     * 打开UI给指定玩家,并设置回调函数
     * @param rpgPlayer 玩家对象
     * @param callBack 回调函数
     */
    default void open(RPGPlayer rpgPlayer, CallBack callBack) {
        //获取玩家的ArcartXPlayer对象
        ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();

        //将回调函数注册到玩家数据中
        arcartXPlayer.getCallbacks().put("OpenCallBack:" + getId(), callBack);
        //发送打开UI的网络消息
        NetworkMessageSender.sendOpenUI(rpgPlayer, getId());
    }

    /**
     * 关闭指定玩家的UI
     * @param rpgPlayer 玩家对象
     */
    default void close(RPGPlayer rpgPlayer) {
        //发送关闭UI的网络消息
        NetworkMessageSender.sendCloseUI(rpgPlayer, getId());
    }

    /**
     * 向指定玩家发送UI数据包
     * @param rpgPlayer 玩家对象
     * @param handlerName 处理器名称
     * @param packet 数据包对象
     */
    default void sendPacket(RPGPlayer rpgPlayer, String handlerName, Object packet) {
        //发送屏幕数据包
        NetworkMessageSender.sendScreenPacket(rpgPlayer, handlerName, packet, getId());
    }

    /**
     * 使用基础数据包发送必定为map格式
     * Map
     *      code 发送结果的代码
     *      message 实际的包内容
     * @param player
     * @param basePacket
     */
    default void sendPacket(RPGPlayer player, BasePacket basePacket){
        NetworkMessageSender.sendScreenPacket(player, basePacket.getHandlerName(), basePacket.getPacket(), getId());
    }






    /**
     * 在客户端的UI中运行代码
     * @param rpgPlayer 玩家对象
     * @param code 要运行的代码
     */
    default void run(RPGPlayer rpgPlayer, String code) {
        //发送运行代码的网络消息
        NetworkMessageSender.sendUIRunCode(rpgPlayer, getId(), code);
    }






}
