package org.qiuhua.server.module.dungeon.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DungeonConfig implements IConfig {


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
        if(!(new File(FileUtils.getDataFolder() , "dungeon/config.yml").exists())){
            FileUtils.saveResource("dungeon/config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("dungeon/config.yml");
        dungeonRecordSize = config.getInt("DungeonRecordSize", dungeonRecordSize);
        ui_displayDepth = config.getInt("UI.displayDepth", ui_displayDepth);
        vote_time = config.getInt("Vote.time", vote_time);
        vote_cd = config.getInt("Vote.cd", vote_cd);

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
