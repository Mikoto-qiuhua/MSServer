package org.qiuhua.server.module.storage;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;

/**
 * 存储模块配置。
 *
 * <p>Redis 连接参数由存储模块统一持有：存储自身固定使用 0 号库，
 * 其他模块通过 {@code RedisManager.register(name, database)} 声明自己的库编号，
 * 但连接参数仍复用本配置，不需要各自维护。</p>
 *
 * <p>当前只包含 Redis 与缓存相关字段，阶段 0 会补齐 profile、MySQL、保存策略等。
 * 配置不支持热重载，修改后必须重启。</p>
 */
public final class StorageConfig implements IConfig {

    /** 配置文件相对路径。 */
    private static final String CONFIG_PATH = "storage/config.yml";

    /** Redis 主机地址。 */
    public static String redisHost = "127.0.0.1";
    /** Redis 端口。 */
    public static int redisPort = 6379;
    /** Redis 密码，为空表示不鉴权。 */
    public static String redisPassword = "";
    /** 单条命令超时时间，毫秒。 */
    public static long redisTimeoutMs = 500;
    /** 未连接时的探活/重连间隔，秒。 */
    public static int redisRetryIntervalSeconds = 5;

    /** 是否启用玩家数据缓存。 */
    public static boolean cacheEnabled = false;
    /** 模块缓存默认 TTL，秒。 */
    public static int cacheTtlSeconds = 1800;
    /** Redis 恢复后是否清空 0 号库。 */
    public static boolean cacheFlushOnReconnect = true;

    /**
     * 加载配置；首次启动时从资源目录生成默认文件。
     */
    @Override
    public void load() {
        if (!new File(FileUtils.getDataFolder(), CONFIG_PATH).exists()) {
            FileUtils.saveResource(CONFIG_PATH, false);
        }
        YamlConfiguration config = FileUtils.loadFile(CONFIG_PATH);

        redisHost = config.getString("storage.redis.host", redisHost);
        redisPort = config.getInt("storage.redis.port", redisPort);
        redisPassword = config.getString("storage.redis.password", "");
        redisTimeoutMs = Math.max(50L, config.getLong("storage.redis.timeoutMs", redisTimeoutMs));
        redisRetryIntervalSeconds = Math.max(1,
                config.getInt("storage.redis.retryIntervalSeconds", redisRetryIntervalSeconds));

        cacheEnabled = config.getBoolean("storage.cache.enabled", cacheEnabled);
        cacheTtlSeconds = Math.max(0, config.getInt("storage.cache.ttlSeconds", cacheTtlSeconds));
        cacheFlushOnReconnect = config.getBoolean("storage.cache.flushOnReconnect", cacheFlushOnReconnect);
    }

    @Override
    public void reload() {
        MSLogger.warn("存储配置不允许重新加载，请重启服务器！");
    }
}
