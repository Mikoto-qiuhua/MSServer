package org.qiuhua.server.arcartx.core.controller;

import net.minestom.server.MinecraftServer;
import org.qiuhua.server.arcartx.core.config.animation.Controller;
import org.qiuhua.server.arcartx.network.packet.NetworkMessageSender;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;

public class ControllerRegistry {

    /**
     * 存储ax自身加载的控制器
     */
    public static final Map<String, Controller> controllers = new HashMap<>();


    /**
     * 从YamlConfiguration对象注册控制器
     * @param id 控制器ID
     * @param src Yaml配置源
     */
    public static void register(String id, YamlConfiguration src) {
        controllers.put(id, new Controller(src));
    }

    /**
     * 从Yaml字符串注册控制器
     * @param id 控制器ID
     * @param src Yaml格式的字符串
     */
    public static void register(String id, String src) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(src));
        controllers.put(id, new Controller(yaml));
    }

    /**
     * 从Yaml文件注册控制器
     * @param id 控制器ID
     * @param src Yaml文件
     */
    public static void register(String id, File src) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(src);
        controllers.put(id, new Controller(yaml));
    }

    /**
     * 取消注册控制器
     * @param id 要取消注册的控制器ID
     */
    public static void unregister(String id) {
        controllers.remove(id);
    }

    /**
     * 同步所有玩家的控制器数据
     * 向所有在线玩家发送控制器更新数据包
     */
    public static void syncPlayers() {
        MinecraftServer.getConnectionManager().getOnlinePlayers().forEach(player -> {
            RPGPlayer rpgPlayer = (RPGPlayer) player;
            NetworkMessageSender.sendController(rpgPlayer);
        });
    }

    /**
     * 获取全部动作控制器
     * @return
     */
    public static Map<String, Controller> getAllController(){
        return controllers;
    }

}
