package org.qiuhua.server.arcartx.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.event.entity.EntitySpawnEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.timer.TaskSchedule;
import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.core.entity.IArcartXEntity;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.event.client.ClientChannelEvent;
import org.qiuhua.server.arcartx.event.client.ClientEntityJoinEvent;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.arcartx.network.OutgoingPacketDispatcher;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.module.login.event.JoinServerEvent;
import org.qiuhua.server.module.monster.entity.NPCEntity;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.event.PlayerJumpEvent;

public class ArcartXListener {




    public ArcartXListener(){
        MinecraftServer.getGlobalEventHandler().addListener(ClientInitializedEvent.Start.class, this::onClientInitializedEventStart);
        MinecraftServer.getGlobalEventHandler().addListener(ClientInitializedEvent.End.class, this::onClientInitializedEnd);
        MinecraftServer.getGlobalEventHandler().addListener(PlayerDisconnectEvent.class, this::onPlayerDisconnectEvent);
        MinecraftServer.getGlobalEventHandler().addListener(PlayerSpawnEvent.class, this::onPlayerSpawnEvent);
        MinecraftServer.getGlobalEventHandler().addListener(PlayerJumpEvent.class, this::onPlayerJumpEvent);
        MinecraftServer.getGlobalEventHandler().addListener(ClientEntityJoinEvent.class, this::onClientEntityJoinEvent);
        MinecraftServer.getGlobalEventHandler().addListener(PlayerSpawnEvent.class, this::onPlayerFirstSpawnEvent);
    }



    /**
     * 向加入的玩家客户端发送秘钥
     * @param event
     */
    public void onPlayerFirstSpawnEvent(PlayerSpawnEvent event){
        RPGPlayer player = (RPGPlayer) event.getPlayer();
        if(event.isFirstSpawn()){
            MinecraftServer.getGlobalEventHandler().call(new ClientChannelEvent(player));
            NetworkMessageSender.sendPlayerJoinPacket(player);
            //这里创建一个定时任务用于在指定时间后检查玩家是否已经成功连接客户端mod
            player.scheduler().buildTask(()->{
                if(!player.getArcartXEntity().isSentResource()){
                    player.kick("请安装并启用 ArcartX 客户端模组后重新进入服务器");
                }
            }).delay(TaskSchedule.seconds(Math.max(1, Setting.connectionTimeoutSeconds))).schedule();
        }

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
     * 客户端初始化完成 call玩家进入服务器包
     * 若启用默认玩家模型且玩家未设置模型，则设置为默认模型 "__default_player__"
     *
     * @param event
     */
    public void onClientInitializedEnd(ClientInitializedEvent.End event) {
        ArcartXPlayer arcartXPlayer = event.getPlayer().getArcartXEntity();
        if(arcartXPlayer == null) return;
        if(arcartXPlayer.getPlayerModel().isEmpty()){
            arcartXPlayer.setModel("__default_player__", 1.0);
        }
        JoinServerEvent joinServerEvent = new JoinServerEvent(event.getPlayer());
        MinecraftServer.getGlobalEventHandler().call(joinServerEvent);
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
        OutgoingPacketDispatcher.disconnect(player.getUuid(), player.getPlayerConnection());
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
