package org.qiuhua.server.module.storage.cache;

import java.util.concurrent.CompletableFuture;

/**
 * 缓存关闭时的空实现。
 *
 * <p>读永远未命中，写永远成功但不做任何事；这样有缓存和无缓存
 * 走同一套调用路径，业务代码不需要判断开关。</p>
 */
public final class NoopPlayerCache implements PlayerCache {

    @Override
    public boolean enabled() {
        return false;
    }

    @Override
    public CompletableFuture<CacheValue> get(String key, long version, long fence) {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> put(String key, String value, long version, long fence, long ttlSeconds) {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> clearAll() {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void close() {
        // 无资源可关闭
    }
}
