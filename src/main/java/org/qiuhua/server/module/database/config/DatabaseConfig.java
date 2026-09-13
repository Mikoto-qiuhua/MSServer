package org.qiuhua.server.module.database.config;

import org.qiuhua.server.base.config.IConfig;
import org.qiuhua.server.utils.FileUtils;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.yaml.file.YamlConfiguration;

import java.io.File;

/**
 * 数据库框架配置，负责从 dataFolder/config.yml 加载持久化数据库和 Redis 设置。
 * 密码默认保持为空，不会在首次生成的配置文件中写入敏感凭据。
 */
public class DatabaseConfig implements IConfig {
    /** 持久化数据库类型。 */
    public static DatabaseType type = DatabaseType.SQLITE;
    /** MySQL 主机地址。 */
    public static String mysqlHost = "127.0.0.1";
    /** MySQL 端口。 */
    public static int mysqlPort = 3306;
    /** MySQL 数据库名称。 */
    public static String mysqlDatabase = "ServerData";
    /** MySQL 用户名。 */
    public static String mysqlUsername = "root";
    /** MySQL 密码，运行期从配置加载。 */
    public static String mysqlPassword = "";
    /** MySQL 连接池最小空闲连接数。 */
    public static int mysqlMinIdle = 5;
    /** MySQL 连接池最大连接数。 */
    public static int mysqlMaxPool = 20;
    /** MySQL 获取连接超时时间，单位为毫秒。 */
    public static long mysqlConnectionTimeout = 30000;
    /** MySQL 空闲连接超时时间，单位为毫秒。 */
    public static long mysqlIdleTimeout = 600000;
    /** MySQL 连接池最大生命周期，单位为毫秒。 */
    public static long mysqlMaxLifetime = 1800000;
    /** MySQL 保存累计失败次数达到该值后降级到 SQLite。 */
    public static int mysqlFallbackFailureThreshold = 3;
    /** 是否启用 Redis。 */
    public static boolean redisEnabled;
    /** Redis 主机地址。 */
    public static String redisHost = "127.0.0.1";
    /** Redis 端口。 */
    public static int redisPort = 6379;
    /** Redis 密码，运行期从配置加载。 */
    public static String redisPassword = "";
    /** Redis 数据库编号。 */
    public static int redisDatabase;
    /** 玩家数据缓存 TTL，单位为秒。 */
    public static int playerDataTtl = 300;
    
    /** 自动保存间隔，单位为分钟。 */
    public static int autoSave = 15;
    /** 玩家登录后延迟加载数据的 tick 数。 */
    public static int loadDelay = 40;

    /**
     * 加载数据库配置；配置文件不存在时从资源目录生成默认文件。
     */
    @Override
    public void load() {
        if (!(new File(FileUtils.getDataFolder() , "database/config.yml").exists())){
            FileUtils.saveResource("database/config.yml", false);
        }
        YamlConfiguration config = FileUtils.loadFile("database/config.yml");
        String typeName = config.getString("persistence.type", "sqlite");
        type = DatabaseType.valueOf(typeName.toUpperCase());
        mysqlHost = config.getString("persistence.mysql.host", mysqlHost);
        mysqlPort = config.getInt("persistence.mysql.port", mysqlPort);
        mysqlDatabase = config.getString("persistence.mysql.database", mysqlDatabase);
        mysqlUsername = config.getString("persistence.mysql.username", mysqlUsername);
        mysqlPassword = config.getString("persistence.mysql.password", "");
        mysqlMinIdle = config.getInt("persistence.mysql.pool.minimumIdle", mysqlMinIdle);
        mysqlMaxPool = config.getInt("persistence.mysql.pool.maximumPoolSize", mysqlMaxPool);
        mysqlConnectionTimeout = config.getLong("persistence.mysql.pool.connectionTimeout", mysqlConnectionTimeout);
        mysqlMaxLifetime = config.getLong("persistence.mysql.pool.maxLifetime", mysqlMaxLifetime);
        redisEnabled = config.getBoolean("redis.enabled", false);
        redisHost = config.getString("redis.host", redisHost);
        redisPort = config.getInt("redis.port", redisPort);
        redisPassword = config.getString("redis.password", "");
        redisDatabase = config.getInt("redis.database", redisDatabase);
        playerDataTtl = config.getInt("redis.playerDataTtl", playerDataTtl);
        autoSave = config.getInt("autoSave", autoSave);
        loadDelay = config.getInt("loadDelay", loadDelay);
    }


    @Override
    public void reload() {
        MSLogger.warn("注意 此配置不允许重新加载,请重启服务器！");
    }
}
