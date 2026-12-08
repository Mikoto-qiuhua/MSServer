package org.qiuhua.server.module.login.listener;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.event.player.*;
import org.qiuhua.server.arcartx.event.client.ClientChannelEvent;
import org.qiuhua.server.arcartx.core.config.Setting;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.base.world.AbstractWorldInstance;
import org.qiuhua.server.arcartx.event.client.ClientInitializedEvent;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.database.ui.LoadingMainUi;
import org.qiuhua.server.module.login.LoginManager;
import org.qiuhua.server.module.login.config.LoginConfig;
import org.qiuhua.server.module.login.database.LoginDataModule;
import org.qiuhua.server.module.login.event.JoinServerEvent;
import org.qiuhua.server.module.login.event.LoginSuccessfulEvent;
import org.qiuhua.server.module.login.ui.LoginMainUi;
import org.qiuhua.server.module.player.PlayerState;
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
        LoginManager.loginNode.addListener(PlayerMoveEvent.class, this::onPlayerMoveEvent);
        LoginManager.loginNode.addListener(JoinServerEvent.class, this::onJoinServerEvent);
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
     * 玩家加入服务器后触发登入功能
     * 这里唤起登入
     * @param event
     */
    public void onJoinServerEvent(JoinServerEvent event){
        if(event.isCancelled()) return;
        RPGPlayer rpgPlayer = event.getPlayer();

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

        //打开加载界面
        LoadingMainUi.open(rpgPlayer);
        //加载玩家的数据 加载失败就踢出去
        LoginDataModule loginModule = (LoginDataModule) DatabaseManager.getModule("LOGIN");
        loginModule.loadData(rpgPlayer).thenAccept(data -> {
            if(data != null) loginModule.applyData(rpgPlayer, data);
            //玩家线程先应用账号记录，再允许认证请求。
            rpgPlayer.scheduleNextTick(_->{
                if(!rpgPlayer.isOnline() || rpgPlayer.getPlayerState() != PlayerState.Unauthenticated) return;
                if(data != null) loginModule.applyData(rpgPlayer, data);
                rpgPlayer.setPlayerState(PlayerState.Authenticating);

                //注册过 并且登入地址符合免登入地址 则为其自动登入
                if(rpgPlayer.getLoginData().getPassword() != null){
                    SocketAddress address = rpgPlayer.getPlayerConnection().getRemoteAddress();
                    if (address instanceof InetSocketAddress inetAddress) {
                        String ip = inetAddress.getAddress().getHostAddress();
                        if(isIpAllowed(ip, LoginConfig.autoLoginIP)){
                            LoginManager.login(rpgPlayer, rpgPlayer.getLoginData().getPassword());
                            MSLogger.info(rpgPlayer, "自动登入成功 IP:{}", ip);
                            return;
                        }
                    }
                }
                //否则给玩家打开登入界面
                LoginMainUi.open(rpgPlayer);
            });
        }).exceptionally(ex -> {
            MSLogger.error(rpgPlayer, "登录数据加载失败", ex);
            rpgPlayer.kick("数据加载失败");
            return null;
        });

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
