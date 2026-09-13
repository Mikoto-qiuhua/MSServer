package org.qiuhua.server.module.login.ui;

import net.minestom.server.entity.Player;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.arcartx.core.ui.ArcartXUIRegistry;
import org.qiuhua.server.arcartx.core.ui.adapter.ArcartXUI;
import org.qiuhua.server.arcartx.core.ui.adapter.CallBackType;
import org.qiuhua.server.module.login.data.LoginData;
import org.qiuhua.server.module.login.LoginManager;
import org.qiuhua.server.module.login.config.LoginConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.TimeUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.time.LocalDateTime;
import java.util.*;

public class LoginMainUi implements IConfig {

    private final String UI_ID = "Login:Main";

    /**
     * 界面对象
     */
    private static ArcartXUI arcartXUI;

    private static YamlConfiguration config;



    /**
     * 重载配置
     */
    @Override
    public void reload() {
        if (!(new File(FileUtils.getDataFolder() , "login/ui.yml").exists())){
            FileUtils.saveResource("login/ui.yml", false);
        }
        config = FileUtils.loadFile("login/ui.yml");
        ArcartXUIRegistry.reload(UI_ID, config);
        MSLogger.info("已重新加载登入界面UI | ID: {}", UI_ID);

    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "login/ui.yml").exists())){
            FileUtils.saveResource("login/ui.yml", false);
        }
        config = FileUtils.loadFile("login/ui.yml");
        registerUi();
    }


    private void registerUi(){
        arcartXUI = ArcartXUIRegistry.register(UI_ID, config);
        //回调函数 包处理
        arcartXUI.registerCallBack(CallBackType.PACKET, callData -> {
            //包头
            String identifier = callData.getIdentifier();
            //数据合集
            List<String> data = callData.getData();
            Player player = callData.getPlayer();
            if(data.isEmpty()) return;
            MSLogger.debug("{} 收到包 {} | {}", UI_ID, identifier, data);
            if(player instanceof RPGPlayer rpgPlayer){
                switch (identifier){
                    //注册的数据包
                    case "register":
                        if(data.size() == 1){
                            //如果注册成功就关掉界面
                            if(LoginManager.register(rpgPlayer, data.getFirst())){
                                arcartXUI.close(rpgPlayer);
                                String meg = LoginConfig.getMessage("registerSuccessful", rpgPlayer);
                                if(meg != null && !meg.isEmpty()){
                                    rpgPlayer.sendTopMessage(5, meg);
                                }
                            }else {
                                String meg = LoginConfig.getMessage("registerFail", rpgPlayer);
                                if(meg != null && !meg.isEmpty()){
                                    rpgPlayer.sendTopMessage(5, meg);
                                }
                            }
                        }
                        break;
                    case "login":
                        if(data.size() == 1){
                            //如果登入成功就关掉界面
                            if(LoginManager.login(rpgPlayer, data.getFirst())){
                                arcartXUI.close(rpgPlayer);
                                String meg = LoginConfig.getMessage("loginSuccessful", rpgPlayer);
                                if(meg != null && !meg.isEmpty()){
                                    rpgPlayer.sendTopMessage(5, meg);
                                }
                            }else {
                                String meg = LoginConfig.getMessage("loginFail", rpgPlayer, Map.of("attempts", (LoginConfig.timeout_max_attempts - rpgPlayer.getLoginData().getAttempts())));
                                if(meg != null && !meg.isEmpty()){
                                    rpgPlayer.sendTopMessage(5, meg);
                                }
                            }
                        }
                        break;

                }
            }
        });
        MSLogger.info("已注册登入界面UI | ID: {}", UI_ID);
    }


    /**
     * 打开界面
     * @param rpgPlayer
     */
    public static void open(RPGPlayer rpgPlayer){
        arcartXUI.open(rpgPlayer, ()->{
            sendInitializationPacket(rpgPlayer);
        });
    }

    /**
     * 关闭界面
     * @param rpgPlayer
     */
    public static void close(RPGPlayer rpgPlayer){
        arcartXUI.close(rpgPlayer);
    }


    /**
     * 发送初始化数据包
     * 数据结构
     *      type 是登入还是注册 register/login
     *      name 玩家用的名字
     *      uuid 玩家的uuid
     *      lastTimeLogin 上次登入的时间 序列化后的格式
     * @param rpgPlayer
     */
    public static void sendInitializationPacket(RPGPlayer rpgPlayer){
        Map<String, Object> packet = new HashMap<>();
        LoginData loginData = rpgPlayer.getLoginData();
        if(loginData.getPassword() == null){
            packet.put("type", "register");
        }else {
            packet.put("type", "login");
        }
        packet.put("name", rpgPlayer.getUsername());
        packet.put("uuid", rpgPlayer.getUuid().toString());
        Long lastTimeLogin = loginData.getLastTimeLogin();
        String time = "无";
        if(lastTimeLogin != null){
            LocalDateTime localDateTime = TimeUtils.ofTimestamp(lastTimeLogin);
            time = TimeUtils.formatChinese(localDateTime);
        }
        packet.put("lastTimeLogin", time);
        arcartXUI.sendPacket(rpgPlayer, "InitializationPacket", packet);
    }


}
