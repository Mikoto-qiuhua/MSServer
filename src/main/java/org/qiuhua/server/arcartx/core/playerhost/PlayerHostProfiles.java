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

    /**
     * 宿主配置目录，相对服务器运行目录
     */
    private static final String FOLDER = "arcartx/player_host";

    /**
     * 随插件分发的示例配置，目录不存在时自动释放
     */
    private static final String SAMPLE = FOLDER + "/示例.yml";

    /**
     * 一份不可变快照，重载成功后整体替换。
     */
    private static volatile Map<String, Map<String, Object>> profiles = Collections.emptyMap();

    /**
     * 配置修订号，客户端用它判断宿主配置是否过期。
     */
    private static volatile long revision = 0L;

    /**
     * 获取当前宿主配置快照。
     *
     * @return 不可变的配置 ID 到原始配置映射
     */
    public static Map<String, Map<String, Object>> snapshotProfiles() {
        return profiles;
    }

    /**
     * 获取当前配置修订号。
     *
     * @return 修订号，每次配置变化后自增
     */
    public static long revision() {
        return revision;
    }

    /**
     * 获取指定宿主配置。
     *
     * @param id 配置 ID
     * @return 原始配置映射，不存在时返回 null
     */
    public static Map<String, Object> profile(String id) {
        return profiles.get(id);
    }

    /**
     * 重载配置，并同步所有已握手玩家的设置与外观。
     */
    @Override
    public void reload() {
        load();
        syncPlayers();
    }

    /**
     * 从 arcartx/player_host 读取并校验所有宿主配置。
     * 读取失败时保留上一份快照。
     */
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

    /**
     * 发布新快照；内容未变化时不递增修订号。
     *
     * @param next 新配置快照
     */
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

    /**
     * 将 YAML 配置段递归转换为普通 Map，便于发送给客户端和校验。
     *
     * @param section 配置段
     * @return 普通 Map
     */
    private static Map<String, Object> toMap(ConfigurationSection section) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            result.put(key, value instanceof ConfigurationSection child ? toMap(child) : value);
        }
        return result;
    }
}
