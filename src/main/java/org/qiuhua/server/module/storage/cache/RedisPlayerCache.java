package org.qiuhua.server.module.storage.cache;

import org.qiuhua.server.module.storage.StorageConfig;
import org.qiuhua.server.module.storage.redis.RedisChannel;
import org.qiuhua.server.module.storage.redis.RedisManager;
import org.qiuhua.server.utils.logger.MSLogger;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 基于 Redis 的玩家模块缓存。
 *
 * <p>只做策略：key 由模块提供，value 是 {@code {v,f,d}} 信封，读取时校验版本与 fence，
 * 任何异常都降级为“未命中”。连接、重连、超时、可用性全部由
 * {@link RedisManager} 的存储通道负责。</p>
 *
 * <p>存储通道固定使用 0 号库，因此 Redis 恢复后清理的是存储自己的库，
 * 不会影响其他模块注册的通道。</p>
 */
public final class RedisPlayerCache implements PlayerCache {

    private final RedisChannel channel;
    /** 保留引用，关闭时用于注销。 */
    private final Consumer<Boolean> availabilityListener;

    public RedisPlayerCache() {
        this.channel = RedisManager.storage();
        // Redis 掉线期间缓存可能已经落后于 SQL，恢复后整体清空，等待惰性回填。
        this.availabilityListener = available -> {
            if (available && StorageConfig.cacheFlushOnReconnect) {
                clearAll();
            }
        };
        channel.addAvailabilityListener(availabilityListener);
    }

    @Override
    public boolean enabled() {
        return channel.isAvailable();
    }

    /**
     * 读取并校验版本/fence。
     *
     * <p>版本不符、fence 比当前会话新、结构损坏，都按未命中处理并删除该 key，
     * 由调用方回落 SQL 并重新回填。</p>
     */
    @Override
    public CompletableFuture<CacheValue> get(String key, long version, long fence) {
        if (!enabled()) {
            return CompletableFuture.completedFuture(null);
        }
        return channel.get(key).thenApply(json -> {
            if (json == null) {
                return null;
            }
            CacheValue value = CacheValue.decode(json);
            if (value == null) {
                // 结构损坏：删掉，避免每次登录都解析一次脏数据。
                channel.del(key);
                return null;
            }
            if (value.version() != version || value.fence() > fence) {
                // 版本落后或来自更新的会话，都不能用。
                channel.del(key);
                return null;
            }
            return value;
        }).exceptionally(error -> {
            // 缓存读失败只影响速度，不影响正确性。
            MSLogger.debug("玩家数据缓存读取失败，key {}：{}", key, error.getMessage());
            return null;
        });
    }

    @Override
    public CompletableFuture<Void> put(String key, String value, long version, long fence, long ttlSeconds) {
        if (!enabled()) {
            return CompletableFuture.completedFuture(null);
        }
        String json = new CacheValue(version, fence, value).encode();
        return channel.put(key, json, ttlSeconds).exceptionally(error -> {
            // 写缓存失败不能影响已经提交的 SQL 事务。
            MSLogger.debug("玩家数据缓存写入失败，key {}：{}", key, error.getMessage());
            return null;
        });
    }

    @Override
    public CompletableFuture<Void> clearAll() {
        if (!enabled()) {
            return CompletableFuture.completedFuture(null);
        }
        MSLogger.info("Redis 恢复，清空玩家数据缓存库（database={}）", channel.database());
        return channel.flushDatabase().exceptionally(error -> {
            MSLogger.warn("清空玩家数据缓存库失败：{}", error.getMessage());
            return null;
        });
    }

    @Override
    public void close() {
        // 只注销监听，连接由 RedisManager.closeAll() 统一关闭。
        channel.removeAvailabilityListener(availabilityListener);
    }
}
