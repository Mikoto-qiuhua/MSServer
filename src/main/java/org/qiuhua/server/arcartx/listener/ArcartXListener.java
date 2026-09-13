package org.qiuhua.server.arcartx.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.event.entity.EntityDamageEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.event.client.ClientChannelEvent;
import org.qiuhua.server.arcartx.event.client.ClientEntityJoinEvent;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.module.login.event.JoinServerEvent;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.event.PlayerJumpEvent;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.UUID;

public class ArcartXListener {




    public ArcartXListener(){
        MinecraftServer.getGlobalEventHandler().addListener(ClientInitializedEvent.Start.class, this::onClientInitializedEventStart);
        MinecraftServer.getGlobalEventHandler().addListener(ClientInitializedEvent.End.class, this::onClientInitializedEnd);
        MinecraftServer.getGlobalEventHandler().addListener(PlayerDisconnectEvent.class, this::onPlayerDisconnectEvent);
        MinecraftServer.getGlobalEventHandler().addListener(PlayerSpawnEvent.class, this::onPlayerSpawnEvent);
        MinecraftServer.getGlobalEventHandler().addListener(PlayerJumpEvent.class, this::onPlayerJumpEvent);
        MinecraftServer.getGlobalEventHandler().addListener(ClientEntityJoinEvent.class, this::onClientEntityJoinEvent);
    }



    /**
     * 向加入的玩家客户端发送秘钥
     * 2026-6-18 这里修改到登入功能 只有加载好登入数据了才允许发送秘钥开始加载
     * @param event
     */
    public void onJoinServerEvent(JoinServerEvent event){
        if(event.isCancelled()) return;
        RPGPlayer player = event.getPlayer();
        MinecraftServer.getGlobalEventHandler().call(new ClientChannelEvent(player));
        NetworkMessageSender.sendPlayerJoinPacket(player);
    }

    /**
     * 玩家客户端加载完成
     * 给玩家发送配置信息
     *
     * @param event
     */
    public void onClientInitializedEventStart(ClientInitializedEvent.Start event){
        NetworkMessageSender.sendSetting(event.getPlayer());
    }

    /**
     * 客户端初始化完成
     * 若启用默认玩家模型且玩家未设置模型，则设置为默认模型 "__default_player__"
     *
     * @param event
     */
    public void onClientInitializedEnd(ClientInitializedEvent.End event) {
        ArcartXPlayer arcartXPlayer = event.getPlayer().getArcartXEntity();
        if(arcartXPlayer == null) return;
        if(!Setting.playerDefaultModelEnabled) return;
        if(arcartXPlayer.getPlayerModel().isEmpty()){
            arcartXPlayer.setModel("__default_player__", 1.0);
        }
    }

    /**
     * 玩家切换世界时触发
     * 发送世界切换数据包
     * 重新开始实体的可见性检测
     * @param event
     */
    public void onPlayerSpawnEvent(PlayerSpawnEvent event){
        if(event.isFirstSpawn()) return;
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        NetworkMessageSender.sendWorldChange(rpgPlayer, event.getInstance());
        ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
        arcartXPlayer.startSeenBy(rpgPlayer);
    }



    /**
     * 玩家离开服务器 卸载玩家数据
     * @param event
     */
    public void onPlayerDisconnectEvent(PlayerDisconnectEvent event){
        Player player = event.getPlayer();
        //对能看到该玩家的所有玩家执行操作
        player.getViewers().forEach(viewer -> {
            //向其他玩家发送控制器设置消息
            NetworkMessageSender.sendSetController((RPGPlayer) viewer, player.getUuid(), "");
        });
    }

    /**
     * 实体进入玩家视野事件处理器
     * 当某个实体进入玩家的视野范围时触发
     * 启动该实体对玩家的可见性检测
     * @param event
     */
    public void onClientEntityJoinEvent(ClientEntityJoinEvent event){
        //触发的玩家对象
        RPGPlayer rpgPlayer = event.getPlayer();
        //获取实体对象
        Entity entity = rpgPlayer.getInstance().getEntityByUuid(event.getEntityUUID());
        if(entity instanceof IArcartXEntity arcartXEntity){
            arcartXEntity.getArcartXEntity().startSeenBy(rpgPlayer);
        }
    }


    /**
     * 跳跃事件 用于发送跳跃包给其他可见玩家
     * @param event
     */
    public void onPlayerJumpEvent(PlayerJumpEvent event){
        RPGPlayer rpgPlayer = event.getPlayer();
        rpgPlayer.getViewers().forEach(viewer -> {
            NetworkMessageSender.sendPlayerJump((RPGPlayer) viewer, rpgPlayer);
        });
    }



}
