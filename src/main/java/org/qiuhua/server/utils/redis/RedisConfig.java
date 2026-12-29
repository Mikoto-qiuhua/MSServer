package org.qiuhua.server.utils.redis;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;

/**
 * Redis 客户端全局配置。
 *
 * <p>连接参数从存储框架中独立出来：任何功能想用 Redis 都读这一份配置，
 * 不需要依赖 storage 模块。配置不支持热重载，修改后必须重启。</p>
 *
 * <p>库编号按用途隔离：{@code database} 给通用业务使用，
 * {@code cache.database} 给玩家数据缓存使用。缓存恢复后会被整体清空，
 * 所以两者不能相同，否则清缓存会误删其他功能的数据。</p>
 */
public final class RedisConfig implements IConfig {

    /** Redis 主机地址。 */
    public static String host = "127.0.0.1";
    /** Redis 端口。 */
    public static int port = 6379;
    /** Redis 密码，为空表示不鉴权。 */
    public static String password = "";
    /** 通用业务库编号；缓存清理不会影响这个库。 */
    public static int database = 0;
    /** 玩家数据缓存专用库编号；掉线恢复后会被整体清空。 */
    public static int cacheDatabase = 3;
    /** 单条命令超时时间，毫秒。 */
    public static long timeoutMs = 500;
    /** 未连接时的探活/重连间隔，秒。 */
    public static int retryIntervalSeconds = 5;

    /** 配置文件相对路径。 */
    private static final String CONFIG_PATH = "redis/config.yml";

    /**
     * 加载配置；首次启动时从资源目录生成默认文件。
     */
    @Override
    public void load() {
        if (!new File(FileUtils.getDataFolder(), CONFIG_PATH).exists()) {
            FileUtils.saveResource(CONFIG_PATH, false);
        }
        YamlConfiguration config = FileUtils.loadFile(CONFIG_PATH);

        host = config.getString("redis.host", host);
        port = config.getInt("redis.port", port);
        password = config.getString("redis.password", "");
        database = config.getInt("redis.database", database);
        cacheDatabase = config.getInt("redis.cache.database", cacheDatabase);
        timeoutMs = Math.max(50L, config.getLong("redis.timeoutMs", timeoutMs));
        retryIntervalSeconds = Math.max(1, config.getInt("redis.retryIntervalSeconds", retryIntervalSeconds));

        // 两个库共用一个编号时，清缓存会连带清掉业务数据，直接拒绝启动。
        if (database == cacheDatabase) {
            throw new IllegalStateException(
                    "redis.database 与 redis.cache.database 不能相同，否则清理缓存会误删业务数据");
        }
    }

    @Override
    public void reload() {
        MSLogger.warn("Redis 配置不允许重新加载，请重启服务器！");
    }
}
