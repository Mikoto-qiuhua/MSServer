package org.qiuhua.server.module.storage.redis;

import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.module.storage.StorageConfig;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Redis 管理器：整个服务器只有这里能创建 Redis 连接。
 *
 * <p>连接参数（host / port / password / timeout）统一由 {@link StorageConfig} 持有，
 * 其他模块不重复配置；模块需要 Redis 时只声明通道名和 database 编号：</p>
 *
 * <pre>{@code
 * RedisChannel channel = RedisManager.register("PERMISSION", 2);
 * channel.put("permission:uuid", json, 600);
 * }</pre>
 *
 * <p>库编号规则：</p>
 * <ul>
 *   <li>0 号库固定给存储模块自己使用，不允许注册占用；</li>
 *   <li>其他模块使用 1 ~ 15，且编号之间不能重复；</li>
 *   <li>通道名重复注册时，库编号一致视为幂等，返回已有通道；不一致直接报错。</li>
 * </ul>
 *
 * <p>这样做的原因：Redis 只有 16 个库，而清缓存用的是 {@code FLUSHDB}，
 * 一旦多个功能共用一个库，清理缓存就会误删其他功能的数据。</p>
 */
public final class RedisManager {

    /** 存储模块固定使用的库编号，不允许其他模块注册。 */
    public static final int STORAGE_DATABASE = 0;

    /** Redis 默认 16 个库，编号 0 ~ 15。 */
    private static final int MAX_DATABASE = 15;

    /** 存储通道的保留名称。 */
    private static final String STORAGE_CHANNEL_NAME = "storage";

    /** 已注册通道，key 为通道名。 */
    private static final Map<String, RedisChannel> CHANNELS = new ConcurrentHashMap<>();

    /** 存储自身通道，初始化后不为 null。 */
    private static volatile RedisChannel storageChannel;

    /** 初始化标记。 */
    private static volatile boolean initialized;

    private RedisManager() {
    }

    /**
     * 初始化：读取存储配置，创建存储自己的通道（0 号库）。
     *
     * <p>重复调用无副作用；通道连接失败不抛异常，由通道自行探活重连。</p>
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        ConfigManager.loadConfig("storage", "config", new StorageConfig());
        RedisChannel channel = new RedisChannel(STORAGE_CHANNEL_NAME, STORAGE_DATABASE);
        channel.connect();
        CHANNELS.put(STORAGE_CHANNEL_NAME, channel);
        storageChannel = channel;
        initialized = true;
        MSLogger.info("Redis 管理器已初始化，存储通道使用 database={}", STORAGE_DATABASE);
    }

    /**
     * 存储自身使用的通道（0 号库）。
     *
     * <p>玩家数据缓存的读取、写入、恢复后清理都走这个通道。</p>
     */
    public static RedisChannel storage() {
        ensureInitialized();
        return storageChannel;
    }

    /**
     * 注册一个业务通道。
     *
     * <p>连接参数复用存储配置，只声明 database 编号；编号不允许与已有通道重复，
     * 也不允许使用存储专属的 0 号库。</p>
     *
     * @param name     通道名，建议使用模块 ID，便于排查
     * @param database 库编号，1 ~ 15
     * @return 该通道，可直接调用读写命令
     */
    public static synchronized RedisChannel register(String name, int database) {
        ensureInitialized();
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Redis 通道名不能为空");
        }
        if (STORAGE_CHANNEL_NAME.equalsIgnoreCase(name)) {
            throw new IllegalArgumentException("通道名 " + STORAGE_CHANNEL_NAME + " 为存储模块保留");
        }
        if (database <= STORAGE_DATABASE || database > MAX_DATABASE) {
            throw new IllegalArgumentException(
                    "Redis database 必须在 1 ~ " + MAX_DATABASE + " 之间，0 号库为存储模块保留，收到: " + database);
        }

        RedisChannel existing = CHANNELS.get(name);
        if (existing != null) {
            // 同名同库视为重复注册，直接返回，避免模块重复 init 时报错。
            if (existing.database() == database) {
                return existing;
            }
            throw new IllegalStateException("Redis 通道 " + name
                    + " 已注册为 database " + existing.database() + "，不能改为 " + database);
        }
        for (RedisChannel channel : CHANNELS.values()) {
            if (channel.database() == database) {
                throw new IllegalStateException("Redis database " + database
                        + " 已被通道 " + channel.name() + " 占用");
            }
        }

        RedisChannel channel = new RedisChannel(name, database);
        channel.connect();
        CHANNELS.put(name, channel);
        MSLogger.info("已注册 Redis 通道 {}（database={}）", name, database);
        return channel;
    }

    /** 按名称取已注册通道；不存在返回 null。 */
    public static RedisChannel channel(String name) {
        ensureInitialized();
        return CHANNELS.get(name);
    }

    /** 当前已注册的全部通道，只读视图。 */
    public static Map<String, RedisChannel> channels() {
        ensureInitialized();
        return Collections.unmodifiableMap(CHANNELS);
    }

    /** 关闭全部通道，供关服调用。 */
    public static synchronized void closeAll() {
        CHANNELS.values().forEach(RedisChannel::close);
        CHANNELS.clear();
        storageChannel = null;
        initialized = false;
    }

    /** 惰性初始化，保证调用顺序无关。 */
    private static void ensureInitialized() {
        if (!initialized) {
            init();
        }
    }
}
