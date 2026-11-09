package org.qiuhua.server.module.party.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.base.meta.IMeta;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Collection;
import java.util.Map;

public class PartyConfig implements IConfig {

    /**
     * 队伍模块消息配置，消息文件为 party/message.yml。
     */
    private static final PartyMessageConfig MESSAGE_CONFIG = new PartyMessageConfig();

    /**
     * 派对的大小
     */
    public static int size = 4;

    /**
     * 被邀请持续的时间 (秒)
     */
    public static int inviteTime = 10;

    /**
     * 当拒绝邀请后 再次被邀请的间隔 (秒)
     */
    public static int inviteCd = 60;

    /**
     * 派对邀请界面中显示的玩家列表，以派对主人为中心多少格以内的玩家
     */
    public static double inviteNearbyScanRadius = 64;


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
        if(!(new File(FileUtils.getDataFolder() , "party/config.yml").exists())){
            FileUtils.saveResource("party/config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("party/config.yml");
        size = config.getInt("Size", 4);
        inviteTime = config.getInt("InviteTime", 10);
        inviteCd = config.getInt("InviteCd", 60);
        inviteNearbyScanRadius = config.getDouble("InviteNearbyScanRadius", 64);
    }

    /**
     * 注册并加载队伍消息配置，由队伍模块初始化流程调用。
     */
    public static void loadMessageConfig() {
        ConfigManager.loadConfig("party", "message", MESSAGE_CONFIG);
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
