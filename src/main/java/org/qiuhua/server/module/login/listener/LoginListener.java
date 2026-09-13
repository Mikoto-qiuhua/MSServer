package org.qiuhua.server.module.login.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.event.player.*;
import org.qiuhua.server.arcartx.event.client.ClientChannelEvent;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.login.LoginManager;
import org.qiuhua.server.module.login.config.LoginConfig;
import org.qiuhua.server.module.login.database.LoginDataModule;
import org.qiuhua.server.module.login.event.JoinServerEvent;
import org.qiuhua.server.module.login.event.LoginSuccessfulEvent;
import org.qiuhua.server.module.login.ui.LoginMainUi;
import org.qiuhua.server.module.world.WorldManager;
import org.qiuhua.server.module.world.WorldType;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;

public class LoginListener{


    /**
     * 这里的事件只有未登入的情况下才会触发
     */
    public LoginListener(){
        LoginManager.loginNode.addListener(AsyncPlayerConfigurationEvent.class, this::onAsyncPlayerConfigurationEvent);
        LoginManager.loginNode.addListener(PlayerSpawnEvent.class, this::onPlayerSpawnEvent);
        LoginManager.loginNode.addListener(PlayerMoveEvent.class, this::onPlayerMoveEvent);
        LoginManager.loginNode.addListener(JoinServerEvent.class, this::onJoinServerEvent);
        LoginManager.loginNode.addListener(ClientInitializedEvent.End.class, this::onClientInitializedEndEvent);
    }

    /**
     * 为进入的玩家注册出生点
     * @param event
     */
    public void onAsyncPlayerConfigurationEvent(AsyncPlayerConfigurationEvent event){
        RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
        AbstractWorldInstance abstractWorldInstance = WorldManager.getIdleWorld(WorldType.LOBBY);
        if(abstractWorldInstance == null){
            rpgPlayer.kick("未配置可用的LOBBY世界");
            return;
        }
        event.setSpawningInstance(abstractWorldInstance);
        rpgPlayer.setGameMode(GameMode.SPECTATOR);
        rpgPlayer.setRespawnPoint(abstractWorldInstance.getWorldConfigData().getRespawnPoint());
    }

    /**
     * 玩家第一次生成时要call加入服务器事件
     * @param event
     */
    public void onPlayerSpawnEvent(PlayerSpawnEvent event){
        if(event.isFirstSpawn()){
            RPGPlayer rpgPlayer = (RPGPlayer) event.getPlayer();
            MinecraftServer.getGlobalEventHandler().call(new JoinServerEvent(rpgPlayer));
        }
    }


    /**
     * 玩家加入服务器后触发登入功能
     * 这里唤起登入
     * @param event
     */
    public void onJoinServerEvent(JoinServerEvent event){
        if(event.isCancelled()) return;
        RPGPlayer rpgPlayer = event.getPlayer();
        //如果没开登入功能就结束
        if(!LoginConfig.enable){
            return;
        }

        Long nowTime = System.currentTimeMillis();
        Long kickTime = LoginManager.kickTime.get(rpgPlayer.getUuid());
        //检查上次登入时间
        if(kickTime != null && (nowTime - kickTime) < LoginConfig.timeout_attempt_wait){
            event.setCancelled(true);
            rpgPlayer.kick("请稍后尝试进入");
            return;
        }

        //检查用户名长度
        if(!LoginManager.checkUserNameLength(rpgPlayer)){
            event.setCancelled(true);
            rpgPlayer.kick("用户名长度必须在" + LoginConfig.security_min_username_length + "-" + LoginConfig.security_max_username_length);
            return;
        }
        //检查是否符合用户名逻辑
        if(!LoginManager.checkUserNameChars(rpgPlayer)){
            event.setCancelled(true);
            rpgPlayer.kick("用户名含有非法字符");
            return;
        }
        //加载玩家的数据 加载失败就踢出去

        LoginDataModule loginModule = (LoginDataModule) DatabaseManager.getModule("LOGIN");
        loginModule.loadData(rpgPlayer).thenAccept(data -> {
            if(data != null) loginModule.applyData(rpgPlayer, data);
            rpgPlayer.scheduler().scheduleNextTick(() -> {
                if(!rpgPlayer.isOnline()) return;
                //登入数据加载好了才允许加载ax数据
                MinecraftServer.getGlobalEventHandler().call(new ClientChannelEvent(rpgPlayer));
                NetworkMessageSender.sendPlayerJoinPacket(rpgPlayer);
            });
        }).exceptionally(ex -> {
            MSLogger.error(rpgPlayer, "登录数据加载失败", ex);
            rpgPlayer.kick("数据加载失败");
            return null;
        });

    }

    /**
     * 客户端完成加载事件 唤起界面
     * @param event
     */
    public void onClientInitializedEndEvent(ClientInitializedEvent.End event){
        RPGPlayer rpgPlayer = event.getPlayer();
        //如果没开登入功能 直接call登入成功
        if(!LoginConfig.enable){
            rpgPlayer.getLoginData().setLoginSuccessful(true);
            MinecraftServer.getGlobalEventHandler().call(new LoginSuccessfulEvent(rpgPlayer));
            return;
        }
        //如果他的地址是可以跳过登入的
        //注册过的才能跳过登入
        if(rpgPlayer.getLoginData().getPassword() != null){
            SocketAddress address = rpgPlayer.getPlayerConnection().getRemoteAddress();
            if (address instanceof InetSocketAddress inetAddress) {
                String ip = inetAddress.getAddress().getHostAddress();
                if(isIpAllowed(ip, LoginConfig.autoLoginIP)){
                    LoginManager.login(rpgPlayer, rpgPlayer.getLoginData().getPassword());
                    MSLogger.info(rpgPlayer, "自动登入成功IP {}", ip);
                    return;
                }
            }
        }

        LoginMainUi.open(rpgPlayer);
    }

    /**
     * 没登入不能移动
     * @param event
     */
    public void onPlayerMoveEvent(PlayerMoveEvent event){
        event.setCancelled(true);
    }


    private static boolean isIpAllowed(String ip, List<String> allowedPatterns) {
        if (ip == null || allowedPatterns == null) {
            return false;
        }
        for (String pattern : allowedPatterns) {
            if (pattern.contains("*")) {
                // 将通配符模式转换为正则表达式
                String regex = pattern
                        .replace(".", "\\.")  // 转义点号
                        .replace("*", ".*");  // 将*转换为正则的通配符

                if (ip.matches(regex)) {
                    return true;
                }
            } else {
                // 精确匹配
                if (pattern.equals(ip)) {
                    return true;
                }
            }
        }
        return false;
    }

}
