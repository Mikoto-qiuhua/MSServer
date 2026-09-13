package org.qiuhua.server.module.login.config;

import net.minestom.server.utils.TickUtils;
import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.Main;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LoginConfig implements IConfig {

    /**
     * 是否启用登入功能
     */
    public static boolean enable = true;

    /**
     * 密码最小长度
     */
    public static int security_min_password_length = 4;

    /**
     * 密码最大长度
     */
    public static int security_max_password_length = 16;

    /**
     *  密码允许的字符（正则表达式）
     *  ^[a-zA-Z0-9_]+$ 表示只允许字母、数字和下划线
     */
    public static String security_allowed_password_chars = "^[a-zA-Z0-9_]+$";

    /**
     * 用户名最小长度
     */
    public static int security_min_username_length = 3;

    /**
     * 用户名最大长度
     */
    public static int security_max_username_length = 16;

    /**
     *  用户名允许的字符（正则表达式）
     *  ^[a-zA-Z0-9_]+$ 表示只允许字母、数字和下划线
     */
    public static String security_allowed_username_chars = "^[a-zA-Z0-9_]+$";


    /**
     *  登录超时时间 这里内部使用tick记录
     */
    public static int timeout_login_timeout;

    /**
     *  最大尝试次数 超出次数就踢出服务器
     */
    public static int timeout_max_attempts = 3;

    /**
     *  尝试失败后等待时间 这里内部使用毫秒计数
     */
    public static int timeout_attempt_wait;

    /**
     * 允许自动登入的ip(跳过登入)
     */
    public static List<String> autoLoginIP = new ArrayList<>();


    /**
     * 存储消息使用
     */
    public static Map<String, PlaceholderString> message = new HashMap<>();

    /**
     * 重载配置
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        if(!(new File(FileUtils.getDataFolder() , "login/config.yml").exists())){
            FileUtils.saveResource("login/config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("login/config.yml");
        enable = config.getBoolean("Enable", true);
        if(!enable){
            MSLogger.warn("登入功能未启用");
        }
        security_min_password_length = config.getInt("Security.min_password_length", 4);
        security_max_password_length = config.getInt("Security.max_password_length", 16);
        security_allowed_password_chars = config.getString("Security.allowed_password_chars", "^[a-zA-Z0-9_]+$");
        security_min_username_length = config.getInt("Security.min_username_length", 3);
        security_max_username_length = config.getInt("Security.max_username_length", 16);
        security_allowed_username_chars = config.getString("Security.allowed_username_chars", "^[a-zA-Z0-9_]+$");

        timeout_login_timeout = TickUtils.fromDuration(Duration.ofSeconds(config.getInt("Timeout.login_timeout", 60)));
        timeout_max_attempts = config.getInt("Timeout.max_attempts", 3);
        timeout_attempt_wait = config.getInt("Timeout.attempt_wait", 5) * 1000;

        autoLoginIP = config.getStringList("AutoLoginIP");

        message.clear();
        ConfigurationSection messageSection = config.getConfigurationSection("Message");
        if(messageSection != null){
            for(String key : messageSection.getKeys(false) ){
                String m = messageSection.getString(key);
                message.put(key, PlaceholderManager.string(m, ""));
            }
        }

    }




    @Nullable
    public static String getMessage(String key, RPGPlayer rpgPlayer, Map<String, Object> variables) {
        PlaceholderString placeholderString = message.get(key);
        if(placeholderString == null) return null;
        return placeholderString.get(rpgPlayer, null, variables);
    }

    @Nullable
    public static String getMessage(String key, RPGPlayer rpgPlayer) {
        return getMessage(key, rpgPlayer, Map.of());
    }
}
