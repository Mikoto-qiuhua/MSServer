package org.qiuhua.server.base.config;

import org.qiuhua.server.Main;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServerConfig implements IConfig {


    public static Boolean server_onlineMode;
    public static Integer server_compressionThreshold;
    public static String server_ip;
    public static Integer server_port;
    public static String server_logLevel;
    public static List<String> adminList = new ArrayList<>();
    public static int statusMessageTime;

    public static final Map<String, String> JSImports = new HashMap<>();

    public static final Map<String, String> serverFlag = new HashMap<>();


    @Override
    public void reload() {
        MSLogger.warn("注意 此配置不允许重新加载,请重启服务器！");
    }
    @Override
    public void load(){
        if (!(new File(FileUtils.getDataFolder() , "config.yml").exists())){
            FileUtils.saveResource("config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("config.yml");
        server_onlineMode = config.getBoolean("Server.onlineMode", true);
        server_compressionThreshold = config.getInt("Server.compressionThreshold", 256);
        server_ip = config.getString("Server.ip", "0.0.0.0");
        server_port = config.getInt("Server.port", 25565);
        adminList.addAll(config.getStringList("Server.adminList"));
        server_logLevel = config.getString("Server.logLevel", "INFO");
        statusMessageTime = config.getInt("Server.statusMessageTime", -1);


        //导入js依赖
        ConfigurationSection jsSection = config.getConfigurationSection("JSImport");
        if(jsSection != null){
            for(String varName : jsSection.getKeys(false)){
                String className = jsSection.getString(varName);
                JSImports.put(varName, className);
            }
        }


        //导入Flag
        ConfigurationSection flagSection = config.getConfigurationSection("Flag");
        if(flagSection != null){
            for(String key : flagSection.getKeys(false)){
                String value = flagSection.getString(key);
                serverFlag.put(key, value);
            }
        }

    }


}
