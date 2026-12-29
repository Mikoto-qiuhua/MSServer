package org.qiuhua.server.utils.redis;

/**
 * Redis 使用通道，用来隔离不同用途的数据。
 *
 * <p>每个通道绑定一个独立的 database 编号和一条独立连接：
 * 通道之间互不影响，清理其中一个不会影响另一个。</p>
 */
public enum RedisChannel {

    /** 通用业务数据：限流、在线状态、临时令牌等，不会被缓存清理影响。 */
    DEFAULT,

    /** 玩家数据缓存：掉线恢复后允许整体清空。 */
    CACHE;

    /**
     * 当前通道使用的 database 编号。
     *
     * <p>运行时读取配置，保证配置加载完成后拿到的始终是最新值。</p>
     */
    public int database() {
        return this == CACHE ? RedisConfig.cacheDatabase : RedisConfig.database;
    }
}
