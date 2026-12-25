package org.qiuhua.server.module.login;


import net.minestom.server.MinecraftServer;
import net.minestom.server.event.EventFilter;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.trait.PlayerEvent;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.base.listener.EventListenerRegistry;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.login.config.LoginConfig;
import org.qiuhua.server.module.login.config.LoginMessageConfig;
import org.qiuhua.server.module.login.data.LoginData;
import org.qiuhua.server.module.login.database.LoginDataModule;
import org.qiuhua.server.module.login.event.RegisterSuccessfulEvent;
import org.qiuhua.server.module.login.ui.LoginMainUi;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.login.event.LoginSuccessfulEvent;
import org.qiuhua.server.module.login.listener.LoginListener;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LoginManager {

    /**
     * 玩家被踢出的时间记录
     */
    public final static ConcurrentHashMap<UUID, Long> kickTime = new ConcurrentHashMap<>();


    /**
     * 登入节点
     * 这里的内容只有玩家处于非登入状态才执行
     */
    public static final EventNode<PlayerEvent> loginNode = EventNode.type("Login_Node", EventFilter.PLAYER, (((playerEvent, player) -> {
        RPGPlayer rpgPlayer = (RPGPlayer) player;
        PlayerState state = rpgPlayer.getPlayerState();
        return state == PlayerState.Authenticating || state == PlayerState.Unauthenticated;
    })));

    public static void init(){
        EventListenerRegistry.LOWEST.addChild(loginNode);
        ConfigManager.loadConfig("login", "message", new LoginMessageConfig());
        ConfigManager.loadConfig("login", "config", new LoginConfig());
        ConfigManager.loadConfig("login", "ui", new LoginMainUi());
        new LoginListener();
        DatabaseManager.register(new LoginDataModule());
    }


    /**
     * 检查用户名长度
     * @param rpgPlayer
     * @return
     */
    public static boolean checkUserNameLength(RPGPlayer rpgPlayer){
        String name = rpgPlayer.getUsername();
        return name.length() >= LoginConfig.security_min_username_length && name.length() <= LoginConfig.security_max_username_length;
    }

    /**
     * 检查用户名是否有非法字符
     * @param rpgPlayer
     * @return
     */
    public static boolean checkUserNameChars(RPGPlayer rpgPlayer){
        String name = rpgPlayer.getUsername();
        String pattern = LoginConfig.security_allowed_username_chars;
        return name.matches(pattern);
    }


    /**
     * 检查密码长度
     * @param password
     * @return
     */
    public static boolean checkPasswordLength(String password){
        return password.length() >= LoginConfig.security_min_password_length && password.length() <= LoginConfig.security_max_password_length;
    }

    /**
     * 检查密码是否有非法字符
     * @param password
     * @return
     */
    public static boolean checkPasswordChars(String password){
        String pattern = LoginConfig.security_allowed_password_chars;
        return password.matches(pattern);
    }



    /**
     * 注册账号
     * @param rpgPlayer
     * @param password
     * @return
     */
    public static boolean register(RPGPlayer rpgPlayer, String password){
        LoginData loginData = rpgPlayer.getLoginData();
        if(loginData.getPassword() != null || rpgPlayer.getPlayerState() != PlayerState.Unauthenticated) return false;

        //这里检查玩家是否有注册的权限
        if(!rpgPlayer.hasPermission("loginsystem.register")) {
            LoginMessageConfig.instance.sendMessage("NoRegisterPerm", rpgPlayer);
            return false;
        }

        if(checkPasswordChars(password) && checkPasswordLength(password)){
            loginData.setPassword(password);
            loginData.setFirstLogin(System.currentTimeMillis());
            LoginMessageConfig.instance.sendMessage("RegisterSuccessful", rpgPlayer);
            //注册后切换成已读取账号记录
            rpgPlayer.setPlayerState(PlayerState.Authenticating);
            MSLogger.debug(rpgPlayer,"首次注册账号");
            MinecraftServer.getGlobalEventHandler().call(new RegisterSuccessfulEvent(rpgPlayer));
            //顺带触发登入
            login(rpgPlayer, password);
            return true;
        }
        LoginMessageConfig.instance.sendMessage("RegisterFail", rpgPlayer);
        return false;
    }


    /**
     * 登入
     * @param rpgPlayer
     * @param password
     * @return
     */
    public static boolean login(RPGPlayer rpgPlayer, String password){
        LoginData loginData = rpgPlayer.getLoginData();
        if(loginData.getPassword() == null || rpgPlayer.getPlayerState() != PlayerState.Authenticating) return false;

        //这里检查玩家是否有登入的权限
        if(!rpgPlayer.hasPermission("loginsystem.login")) {
            LoginMessageConfig.instance.sendMessage("NoLoginPerm", rpgPlayer);
            return false;
        }

        //如果密码符合
        if(loginData.getPassword().equals(password)){
            Long time = System.currentTimeMillis();
            loginData.setLastTimeLogin(time);
            loginData.setNowLogin(time);
            kickTime.remove(rpgPlayer.getUuid());

            //异步保存登录数据，避免卡线程
            LoginDataModule.instance.saveData(rpgPlayer, loginData);

            LoginMainUi.close(rpgPlayer);

            //触发登入成功之前将玩家状态修改为已登入
            rpgPlayer.setPlayerState(PlayerState.Authenticated);
            MinecraftServer.getGlobalEventHandler().call(new LoginSuccessfulEvent(rpgPlayer));
            MSLogger.debug(rpgPlayer,"成功登入");
            LoginMessageConfig.instance.sendMessage("LoginSuccessful", rpgPlayer);
            return true;
        }else {
            loginData.setAttempts(loginData.getAttempts()+ 1);
            MSLogger.debug(rpgPlayer,"输入了错误的密码 {},累计次数{}/{}", password, loginData.getAttempts(), LoginConfig.timeout_max_attempts);
            if(loginData.getAttempts() >= LoginConfig.timeout_max_attempts){
                rpgPlayer.kick(LoginMessageConfig.instance.getMessage("登入失败次数过多", rpgPlayer));
                kickTime.put(rpgPlayer.getUuid(), System.currentTimeMillis());
            }else {
                LoginMessageConfig.instance.sendMessage("LoginFail", rpgPlayer, null, Map.of("attempts", (LoginConfig.timeout_max_attempts - rpgPlayer.getLoginData().getAttempts())));
            }
            return false;
        }
    }

}
