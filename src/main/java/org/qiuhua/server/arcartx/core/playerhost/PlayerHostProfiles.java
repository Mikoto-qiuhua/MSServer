package org.qiuhua.server.arcartx.core.playerhost;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.qiuhua.server.arcartx.core.entity.data.ArcartXPlayer;
import org.qiuhua.server.arcartx.network.NetworkMessageSender;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 玩家自定义宿主配置。
 *
 * <p>目录为 arcartx/player_host，每个 yml 使用 root 注册宿主配置。
 * 服务端配置会作为稀疏覆盖发送给客户端，客户端再与模型 axmeta 中的 player_host 合并。</p>
 */
public final class PlayerHostProfiles implements IConfig {

    private static final String FOLDER = "arcartx/player_host";
    private static final String SAMPLE = FOLDER + "/示例.yml";

    /**
     * 一份不可变快照，重载成功后整体替换。
     */
    private static volatile Map<String, Map<String, Object>> profiles = Collections.emptyMap();

    /**
     * 配置修订号，客户端用它判断宿主配置是否过期。
     */
    private static volatile long revision = 0L;

    public static Map<String, Map<String, Object>> snapshotProfiles() {
        return profiles;
    }

    public static long revision() {
        return revision;
    }

    public static Map<String, Object> profile(String id) {
        return profiles.get(id);
    }

    @Override
    public void reload() {
        load();
        syncPlayers();
    }

    @Override
    public void load() {
        Map<String, Map<String, Object>> next = new LinkedHashMap<>();
        try {
            File folder = new File(FileUtils.getDataFolder(), FOLDER);
            if (!folder.exists()) {
                FileUtils.saveResource(SAMPLE, false);
            }
            for (Map.Entry<String, YamlConfiguration> entry : FileUtils.loadFiles(FOLDER).entrySet()) {
                YamlConfiguration config = entry.getValue();
                ConfigurationSection root = config.getConfigurationSection("root");
                if (root == null) {
                    continue;
                }
                for (String id : root.getKeys(false)) {
                    Object raw = root.get(id);
                    if (!(raw instanceof ConfigurationSection section)) {
                        throw new IllegalArgumentException("宿主配置 " + id + " 必须是配置段");
                    }
                    if (next.containsKey(id)) {
                        throw new IllegalArgumentException("宿主配置 ID 重复: " + id);
                    }
                    try {
                        next.put(id, PlayerHostValidation.validateProfile(id, toMap(section)));
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException("文件 " + entry.getKey() + " 配置 " + id + ": " + e.getMessage(), e);
                    }
                }
            }
            publish(next);
            MSLogger.info("加载 {} 个玩家宿主配置", next.size());
        } catch (Exception e) {
            MSLogger.error("玩家宿主配置读取失败，继续使用上一份配置", e);
        }
    }

    private static synchronized void publish(Map<String, Map<String, Object>> next) {
        if (next.equals(profiles)) {
            return;
        }
        profiles = Collections.unmodifiableMap(new LinkedHashMap<>(next));
        revision++;
    }

    /**
     * 配置重载后同步所有已握手玩家：先发设置快照，再重发外观。
     */
    public static void syncPlayers() {
        if (MinecraftServer.getConnectionManager() == null) {
            return;
        }
        for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            if (!(player instanceof RPGPlayer rpgPlayer)) {
                continue;
            }
            ArcartXPlayer arcartXPlayer = rpgPlayer.getArcartXEntity();
            if (arcartXPlayer == null || arcartXPlayer.getEncryptor() == null) {
                continue;
            }
            NetworkMessageSender.sendSettingReload(rpgPlayer);
            arcartXPlayer.syncAppearanceProfiles();
        }
    }

    private static Map<String, Object> toMap(ConfigurationSection section) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            result.put(key, value instanceof ConfigurationSection child ? toMap(child) : value);
        }
        return result;
    }
}
