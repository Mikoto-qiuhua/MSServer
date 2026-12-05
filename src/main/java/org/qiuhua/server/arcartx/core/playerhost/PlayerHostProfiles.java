package org.qiuhua.server.arcartx.core.playerhost;

import lombok.Getter;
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
public class PlayerHostProfiles implements IConfig {





    public static Map<String, Map<String, Object>> profiles = new LinkedHashMap<>();

    /**
     * 配置修订号，客户端用它判断宿主配置是否过期。
     */
    public static long revision = 0L;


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
     * 重载配置，并同步所有玩家的设置与外观。
     */
    @Override
    public void reload() {
        load();
        syncPlayers();
    }

    /**
     * 加载配置
     */
    @Override
    public void load() {
        profiles.clear();

        if(!(new File(FileUtils.getDataFolder() , "arcartx/player_host").exists())){
            FileUtils.saveResource("arcartx/player_host/示例.yml", false);
        }
        for(Map.Entry<String, YamlConfiguration> entry : FileUtils.loadFiles("arcartx/player_host").entrySet()){
            YamlConfiguration config = entry.getValue();
            ConfigurationSection root = config.getConfigurationSection("root");
            if(root == null){
                continue;
            }

            for(String id : root.getKeys(false)){
                ConfigurationSection section = root.getConfigurationSection(id);
                try {
                    profiles.put(id, PlayerHostValidation.validateProfile(id, section.toMap()));
                } catch (IllegalArgumentException e) {
                    MSLogger.error("文件 {} 配置错误", e, entry.getKey());
                }
            }
        }
        revision++;
        MSLogger.info("加载 {} 个玩家宿主配置", profiles.size());
    }

    /**
     * 配置重载后同步所有已握手玩家：先发设置快照，再重发外观。
     */
    public static void syncPlayers() {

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
}
