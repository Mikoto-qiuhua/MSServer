package org.qiuhua.server.module.dungeon.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class DungeonConfig implements IConfig {

    /**
     * 地牢模块消息配置，消息文件为 dungeon/message.yml。
     */
    private static final DungeonMessageConfig MESSAGE_CONFIG = new DungeonMessageConfig();

    /**
     * 单个玩家单个主题的最大历史记录
     */
    public static int dungeonRecordSize = 20;

    /**
     *
     * 一次发送的地牢深度数量
     */
    public static int ui_displayDepth = 6;

    /**
     * 投票的持续时间(秒)
     */
    public static int vote_time = 30;

    /**
     * 投票失败后的冷却时间(秒)
     */
    public static int vote_cd = 10;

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
        if(!(new File(FileUtils.getDataFolder() , "dungeon/config.yml").exists())){
            FileUtils.saveResource("dungeon/config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("dungeon/config.yml");
        dungeonRecordSize = config.getInt("DungeonRecordSize", dungeonRecordSize);
        ui_displayDepth = config.getInt("UI.displayDepth", ui_displayDepth);
        vote_time = config.getInt("Vote.time", vote_time);
        vote_cd = config.getInt("Vote.cd", vote_cd);
    }

    /**
     * 注册并加载地牢消息配置，由地牢模块初始化流程调用。
     */
    public static void loadMessageConfig() {
        ConfigManager.loadConfig("dungeon", "message", MESSAGE_CONFIG);
    }

    /**
     * 向玩家发送顶部消息。
     * @param key 消息键
     * @param rpgPlayer 接收消息的玩家
     */
    public static void sendMessage(String key, RPGPlayer rpgPlayer) {
        MESSAGE_CONFIG.sendMessage(key, rpgPlayer);
    }

    /**
     * 向玩家发送顶部消息。
     * @param key 消息键
     * @param rpgPlayer 接收消息的玩家
     * @param variables 额外占位符变量
     */
    public static void sendMessage(String key, RPGPlayer rpgPlayer, Map<String, Object> variables) {
        MESSAGE_CONFIG.sendMessage(key, rpgPlayer, variables);
    }

    /**
     * 向一组玩家广播顶部消息。
     * @param key 消息键
     * @param contextPlayer 用于解析占位符的上下文玩家
     * @param receivers 接收消息的玩家
     */
    public static void sendMessage(String key, RPGPlayer contextPlayer, Collection<? extends RPGPlayer> receivers) {
        MESSAGE_CONFIG.sendMessage(key, contextPlayer, receivers);
    }

    @Nullable
    public static String getMessage(String key, RPGPlayer rpgPlayer, Map<String, Object> variables) {
        return MESSAGE_CONFIG.getMessage(key, rpgPlayer, variables);
    }

    @Nullable
    public static String getMessage(String key, RPGPlayer rpgPlayer) {
        return MESSAGE_CONFIG.getMessage(key, rpgPlayer);
    }
}
