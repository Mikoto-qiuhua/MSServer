package org.qiuhua.server.arcartx.core.playerhost;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.ConfigurationSection;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 玩家宿主配置注册表。
 * 配置目录为 arcartx/player_host，每个 YAML 使用 root 节点声明一个或多个宿主配置。
 * 数据以静态方式对外提供，类本身实现 IConfig 以便接入现有配置加载与重载流程。
 */
public class PlayerHostProfiles implements IConfig {

    private static final int MAX_PROFILES = 256;

    private static volatile PlayerHostRegistrySnapshot current = PlayerHostRegistrySnapshot.empty();

    @Override
    public void reload() {
        load();
    }

    @Override
    public void load() {
        File folder = new File(FileUtils.getDataFolder(), "arcartx/player_host");
        if (!folder.exists()) {
            FileUtils.saveResource("arcartx/player_host/示例.yml", false);
        }

        Map<String, YamlConfiguration> files = FileUtils.loadFiles("arcartx/player_host");
        try {
            Map<String, Map<String, Object>> next = new LinkedHashMap<>();
            List<String> fileNames = new ArrayList<>(files.keySet());
            Collections.sort(fileNames);
            for (String fileName : fileNames) {
                YamlConfiguration config = files.get(fileName);
                ConfigurationSection root = config.getConfigurationSection("root");
                if (root == null) {
                    continue;
                }
                for (String id : root.getKeys(false)) {
                    Object value = root.get(id);
                    HostProfileValidation.check(value instanceof ConfigurationSection,
                            "玩家宿主配置 " + id + " 必须是配置段");
                    HostProfileValidation.check(!next.containsKey(id), "玩家宿主配置 ID 重复: " + id);
                    Map<String, Object> profile = sectionMap((ConfigurationSection) value);
                    next.put(id, HostProfileValidation.validate(id, profile));
                }
            }
            publish(next);
            MSLogger.info("加载 {} 个玩家宿主配置", next.size());
        } catch (Exception e) {
            MSLogger.error("玩家宿主配置读取失败，继续使用原有配置", e);
        }
    }

    /**
     * 获取当前注册表快照。
     */
    public static PlayerHostRegistrySnapshot snapshot() {
        return current;
    }

    /**
     * 获取单个宿主配置，不存在时返回 null。
     */
    public static Map<String, Object> profile(String id) {
        return current.profiles().get(id);
    }

    /**
     * 运行时注册或覆盖一个宿主配置。
     * 传入 null 字段可作为继承删除标记。
     */
    public static synchronized void register(String id, Map<String, Object> patch) {
        Map<String, Object> valid = HostProfileValidation.validate(id, patch);
        Map<String, Map<String, Object>> next = new LinkedHashMap<>(current.profiles());
        next.put(id, valid);
        publish(next);
    }

    /**
     * 移除一个运行时宿主配置。
     */
    public static synchronized void unregister(String id) {
        HostProfileValidation.requireId(id, "玩家宿主配置 ID");
        if (!current.profiles().containsKey(id)) {
            return;
        }
        Map<String, Map<String, Object>> next = new LinkedHashMap<>(current.profiles());
        next.remove(id);
        publish(next);
    }

    /**
     * 将当前配置同步到所有在线客户端。注册/注销批量修改完成后调用一次即可。
     * 当前阶段不会自动调用该方法，避免影响现有重载流程。
     */
    public static void syncPlayers() {
        MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (player instanceof RPGPlayer rpgPlayer) {
                    rpgPlayer.getArcartXEntity().syncAppearanceProfiles();
                }
            }
        });
    }

    private static synchronized void publish(Map<String, Map<String, Object>> next) {
        HostProfileValidation.check(next.size() <= MAX_PROFILES,
                "玩家宿主配置数量不能超过 " + MAX_PROFILES);
        if (next.equals(current.profiles())) {
            return;
        }
        Map<String, Map<String, Object>> immutable = Collections.unmodifiableMap(new LinkedHashMap<>(next));
        current = new PlayerHostRegistrySnapshot(current.revision() + 1, immutable);
    }

    /**
     * 把 snakeyaml 的配置段递归转换为普通 Map，供校验和运行时注册共用。
     */
    private static Map<String, Object> sectionMap(ConfigurationSection section) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            if (value instanceof ConfigurationSection child) {
                result.put(key, sectionMap(child));
            } else {
                result.put(key, value);
            }
        }
        return result;
    }
}
