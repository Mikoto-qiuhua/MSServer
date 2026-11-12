package org.qiuhua.server.base.config;

import org.jspecify.annotations.Nullable;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class AbstractMessageConfig implements IConfig {

    /**
     * 消息文件所在目录路径。
     */
    private final String path;

    /**
     * 已编译的消息模板。
     */
    private final Map<String, PlaceholderString> messages = new HashMap<>();

    /**
     * 创建消息配置。
     *
     * @param path 模块目录路径，消息文件自动拼接为 {@code path/message.yml}
     */
    protected AbstractMessageConfig(String path) {
        this.path = path;
    }

    /**
     * 重载消息配置。
     */
    @Override
    public final void reload() {
        load();
    }

    /**
     * 加载模块消息文件。
     */
    @Override
    public final void load() {
        String filePath = path + "/message.yml";
        if (!(new File(FileUtils.getDataFolder(), filePath).exists())) {
            FileUtils.saveResource(filePath, false);
        }
        YamlConfiguration config = FileUtils.loadFile(filePath);
        messages.clear();
        for (String key : config.getKeys(false)) {
            String message = config.getString(key);
            if (message == null || message.isEmpty()) {
                continue;
            }
            messages.put(key, PlaceholderManager.string(message, ""));
        }
        MSLogger.info("加载 {} 消息配置 {} 条", filePath, messages.size());
    }

    /**
     * 获取解析后的消息。
     *
     * @param key 消息键
     * @param rpgPlayer 用于解析玩家占位符的玩家
     * @param targetPlayer 用于解析目标玩家占位符的玩家
     * @param variables 额外占位符变量，可为空
     * @return 解析后的消息，消息不存在或为空时返回 null
     */
    @Nullable
    public final String getMessage(String key, @Nullable RPGPlayer rpgPlayer, @Nullable RPGPlayer targetPlayer, Map<String, Object> variables) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        PlaceholderString placeholderString = messages.get(key);
        if (placeholderString == null) {
            return null;
        }
        String message = placeholderString.get(rpgPlayer, targetPlayer, variables);
        if (message == null || message.isEmpty()) {
            return null;
        }
        return message;
    }

    /**
     * 获取解析后的消息。
     *
     * @param key 消息键
     * @param rpgPlayer 用于解析玩家占位符的玩家
     * @param targetPlayer 用于解析目标玩家占位符的玩家
     * @return 解析后的消息，消息不存在或为空时返回 null
     */
    @Nullable
    public final String getMessage(String key, @Nullable RPGPlayer rpgPlayer, @Nullable RPGPlayer targetPlayer) {
        return getMessage(key, rpgPlayer, targetPlayer, Map.of());
    }

    /**
     * 获取解析后的消息。
     *
     * @param key 消息键
     * @param rpgPlayer 用于解析玩家占位符的玩家
     * @return 解析后的消息，消息不存在或为空时返回 null
     */
    @Nullable
    public final String getMessage(String key, @Nullable RPGPlayer rpgPlayer) {
        return getMessage(key, rpgPlayer, rpgPlayer, Map.of());
    }

    /**
     * 向单个玩家发送顶部消息。
     *
     * @param key 消息键
     * @param rpgPlayer 接收玩家
     */
    public final void sendMessage(String key, RPGPlayer rpgPlayer) {
        sendMessage(key, rpgPlayer, rpgPlayer, Map.of());
    }

    /**
     * 向单个玩家发送顶部消息。
     *
     * @param key 消息键
     * @param rpgPlayer 接收玩家
     */
    public final void sendMessage(String key, RPGPlayer rpgPlayer, @Nullable RPGPlayer targetPlayer) {
        sendMessage(key, rpgPlayer, targetPlayer, Map.of());
    }

    /**
     * 向单个玩家发送顶部消息。
     * <p>内部完成玩家在线状态、消息存在性和消息内容检查。</p>
     *
     * @param key 消息键
     * @param rpgPlayer 接收玩家
     * @param targetPlayer 占位符解析目标玩家
     * @param variables 额外占位符变量，可为空
     */
    public final void sendMessage(String key, RPGPlayer rpgPlayer, @Nullable RPGPlayer targetPlayer, Map<String, Object> variables) {
        if (rpgPlayer == null || !rpgPlayer.isOnline()) {
            return;
        }
        String message = getMessage(key, rpgPlayer, targetPlayer, variables);
        if (message == null) {
            return;
        }
        rpgPlayer.sendTopMessage(5, message);
    }


}
