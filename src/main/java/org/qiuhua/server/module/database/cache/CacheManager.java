package org.qiuhua.server.module.database.cache;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 管理 Redis 字符串缓存和跨服发布订阅能力。
 */
public interface CacheManager extends AutoCloseable {
    /**
     * 初始化缓存管理器。
     */
    void init();

    /**
     * 异步读取 Redis 字符串，未启用或未命中时返回 null。
     * @param key Redis key
     * @return 异步缓存内容，未命中时结果为 null
     */
    CompletableFuture<String> getRedis(String key);

    /**
     * 异步写入 Redis 字符串并设置 TTL。
     * @param key Redis key
     * @param value 缓存内容
     * @param ttlSeconds TTL 秒数
     */
    CompletableFuture<Void> putRedis(String key, String value, long ttlSeconds);

    /**
     * 异步删除 Redis key。
     * @param key Redis key
     */
    CompletableFuture<Void> removeRedis(String key);

    /**
     * 异步发布 Redis 消息；Redis 未启用时安全完成。
     * @param channel 频道
     * @param message 消息
     * @return 发布完成 future
     */
    CompletableFuture<Void> publish(String channel, String message);

    /**
     * 注册频道订阅；Redis 未启用时不执行订阅。
     * @param channel 频道
     * @param handler 消息处理器
     */
    void subscribe(String channel, Consumer<String> handler);

    /**
     * 判断 Redis 是否可用。
     * @return Redis 是否启用
     */
    boolean isRedisEnabled();
}
