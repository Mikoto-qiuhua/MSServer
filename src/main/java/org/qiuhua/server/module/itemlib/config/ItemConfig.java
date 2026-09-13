package org.qiuhua.server.module.itemlib.config;

import java.io.File;
import java.util.List;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

/**
 * 物品库配置目录扫描器。
 */
public class ItemConfig implements IConfig {

    /**
     * 节点最大递归深度。
     */
    public static int maxRecursionDepth;

    /**
     * 未知节点处理策略。
     */
    public static String unknownNodePolicy;

    /**
     * 是否启用即时节点缓存。
     */
    public static boolean instantNodeCache;


    /**
     * 物品库总配置。
     */
    private static YamlConfiguration config;

    /**
     * 重载物品库配置。
     */
    @Override
    public void reload() {
        load();
    }

    /**
     * 加载物品库总配置。
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "itemlib/config.yml").exists())){
            FileUtils.saveResource("itemlib/config.yml", false);
        }
        config = FileUtils.loadFile("itemlib/config.yml");
        maxRecursionDepth = config.getInt("Node.max_recursion_depth", 32);
        unknownNodePolicy = config.getString("Node.unknown_node_policy", "KEEP_AND_WARN");
        instantNodeCache = config.getBoolean("Node.instant_node_cache", false);
    }
}
