package org.qiuhua.server.module.storage.cache;

import java.util.concurrent.CompletableFuture;

/**
 * 玩家模块缓存。
 *
 * <p>这是存储框架的缓存策略层：只决定 key 语义、版本校验和降级，
 * 具体连接与命令交给 {@code RedisManager} 的存储通道。</p>
 *
 * <p>实现必须保证缓存永不阻塞保存主流程：读失败视为未命中，写失败只记日志。</p>
 */
public interface PlayerCache extends AutoCloseable {

    /** 是否启用缓存；Noop 返回 false。 */
    boolean enabled();

    /**
     * 读取模块缓存。
     *
     * @param key     模块 key，默认 {@code 模块ID:玩家UUID}
     * @param version 当前 player_meta.data_version
     * @param fence   当前会话 fence
     * @return 命中且版本/fence 合法时返回值，否则 null
     */
    CompletableFuture<CacheValue> get(String key, long version, long fence);

    /**
     * 写入模块缓存。
     *
     * @param key        模块 key
     * @param value      模块数据 JSON
     * @param version    提交后的 data_version
     * @param fence      会话 fence
     * @param ttlSeconds TTL，秒；小于等于 0 表示不过期
     */
    CompletableFuture<Void> put(String key, String value, long version, long fence, long ttlSeconds);

    /** 清空本缓存占用的数据；只作用于存储专属的 0 号库。 */
    CompletableFuture<Void> clearAll();

    @Override
    void close();
}
