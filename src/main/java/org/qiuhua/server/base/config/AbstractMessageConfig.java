package org.qiuhua.server.base.config;

import org.jetbrains.annotations.Nullable;
import org.qiuhua.server.module.placeholder.PlaceholderManager;
import org.qiuhua.server.module.placeholder.PlaceholderString;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * 模块消息配置基类。
 * <p>消息统一存放在 {@code <namespace>/message.yml}，不再占用模块 {@code config.yml} 的顶层 Message 键。</p>
 * <p>子类构造时传入命名空间，基类会自动注册并加载对应的消息文件。</p>
 */
public abstract class AbstractMessageConfig implements IConfig {

    /**
     * 消息文件所属的模块命名空间。
     */
    private final String namespace;

    /**
     * 已编译的消息模板。
     */
    private final Map<String, PlaceholderString> messages = new HashMap<>();

    /**
     * 创建消息配置并自动加载。
     *
     * @param namespace 模块命名空间，同时作为消息文件所在目录
     */
    protected AbstractMessageConfig(String namespace) {
        this.namespace = namespace;
        ConfigManager.loadConfig(namespace, "message", this);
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
        String path = namespace + "/message.yml";
        if (!(new File(FileUtils.getDataFolder(), path).exists())) {
            FileUtils.saveResource(path, false);
        }
        YamlConfiguration config = FileUtils.loadFile(path);
        messages.clear();
        for (String key : config.getKeys(false)) {
            String message = config.getString(key);
            if (message == null || message.isEmpty()) {
                continue;
            }
            messages.put(key, PlaceholderManager.string(message, ""));
        }
        MSLogger.info("加载 {} 消息配置 {} 条", namespace, messages.size());
    }

    /**
     * 获取解析后的消息。
     *
     * @param key 消息键
     * @param player 用于解析玩家占位符的玩家
     * @param variables 额外占位符变量，可为空
     * @return 解析后的消息，消息不存在或为空时返回 null
     */
    @Nullable
    public final String getMessage(String key, @Nullable RPGPlayer player, @Nullable Map<String, Object> variables) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        PlaceholderString placeholderString = messages.get(key);
        if (placeholderString == null) {
            return null;
        }
        String message = placeholderString.get(player, null, variables == null ? Map.of() : variables);
        if (message == null || message.isEmpty()) {
            return null;
        }
        return message;
    }

    /**
     * 获取解析后的消息。
     *
     * @param key 消息键
     * @param player 用于解析玩家占位符的玩家
     * @return 解析后的消息，消息不存在或为空时返回 null
     */
    @Nullable
    public final String getMessage(String key, @Nullable RPGPlayer player) {
        return getMessage(key, player, Map.of());
    }

    /**
     * 向单个玩家发送顶部消息。
     *
     * @param key 消息键
     * @param player 接收玩家
     */
    public final void sendMessage(String key, @Nullable RPGPlayer player) {
        sendMessage(key, player, Map.of());
    }

    /**
     * 向单个玩家发送顶部消息。
     * <p>内部完成玩家在线状态、消息存在性和消息内容检查。</p>
     *
     * @param key 消息键
     * @param player 接收玩家
     * @param variables 额外占位符变量，可为空
     */
    public final void sendMessage(String key, @Nullable RPGPlayer player, @Nullable Map<String, Object> variables) {
        if (player == null || !player.isOnline()) {
            return;
        }
        String message = getMessage(key, player, variables);
        if (message == null) {
            return;
        }
        player.sendTopMessage(5, message);
    }

    /**
     * 向一组玩家广播顶部消息。
     * <p>消息以 contextPlayer 为上下文解析一次，再逐个发送给在线玩家，避免广播时占位符被替换成接收者。</p>
     *
     * @param key 消息键
     * @param contextPlayer 用于解析占位符的上下文玩家
     * @param receivers 接收玩家
     */
    public final void sendMessage(String key, @Nullable RPGPlayer contextPlayer,
                                  @Nullable Collection<? extends RPGPlayer> receivers) {
        sendMessage(key, contextPlayer, receivers, Map.of());
    }

    /**
     * 向一组玩家广播顶部消息。
     * <p>内部完成消息存在性、消息内容、接收玩家为空和在线状态检查。</p>
     *
     * @param key 消息键
     * @param contextPlayer 用于解析占位符的上下文玩家
     * @param receivers 接收玩家
     * @param variables 额外占位符变量，可为空
     */
    public final void sendMessage(String key, @Nullable RPGPlayer contextPlayer,
                                  @Nullable Collection<? extends RPGPlayer> receivers,
                                  @Nullable Map<String, Object> variables) {
        if (receivers == null || receivers.isEmpty()) {
            return;
        }
        String message = getMessage(key, contextPlayer, variables);
        if (message == null) {
            return;
        }
        for (RPGPlayer receiver : receivers) {
            if (receiver == null || !receiver.isOnline()) {
                continue;
            }
            receiver.sendTopMessage(5, message);
        }
    }
}
