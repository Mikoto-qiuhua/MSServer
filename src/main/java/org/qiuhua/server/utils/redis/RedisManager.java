package org.qiuhua.server.utils.redis;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisCommandTimeoutException;
import io.lettuce.core.RedisConnectionException;
import io.lettuce.core.RedisException;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.RedisURI;
import io.lettuce.core.TimeoutOptions;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;
import org.qiuhua.server.utils.scheduler.TimerAsyncTask;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Redis 客户端管理器。
 *
 * <p>只负责基础设施：连接、重连、超时、基础命令、可用性状态与通知。
 * 不负责 key 格式、序列化、降级策略，这些由调用方决定。</p>
 *
 * <p>按 {@link RedisChannel} 区分实例，每个通道一条连接、一个 database 编号。
 * 通道之间互不影响，玩家数据缓存清理不会误伤通用业务数据。</p>
 *
 * <p>所有命令方法返回 {@link CompletableFuture}，失败会真实反映在 future 上，
 * 由调用方决定是降级还是向玩家报错。禁止在 tick 线程上 {@code join()}。</p>
 */
public final class RedisManager {

    /** 全局实例表，按通道缓存；没有使用就不建连接。 */
    private static final Map<RedisChannel, RedisManager> INSTANCES = new ConcurrentHashMap<>();

    /** 探活定时任务的间隔，季度 tick：1 tick = 50ms。 */
    private static final long TICKS_PER_SECOND = 20L;

    private final RedisChannel channel;

    /** 可用性变化监听器；缓存层用它感知“恢复”并清理旧数据。 */
    private final List<Consumer<Boolean>> listeners = new CopyOnWriteArrayList<>();

    private volatile RedisClient client;
    private volatile StatefulRedisConnection<String, String> connection;
    private volatile RedisAsyncCommands<String, String> commands;
    /** 最近一次已知的可用状态。 */
    private volatile boolean available;
    /** 探活任务 ID；-1 表示没有运行。 */
    private volatile long healthTaskId = -1L;
    /** 关闭后不再重连。 */
    private volatile boolean closed;

    private RedisManager(RedisChannel channel) {
        this.channel = channel;
    }

    /**
     * 获取指定通道的管理器，首次调用时建立连接。
     *
     * <p>配置在这里按需加载，调用方不需要关心初始化顺序。</p>
     */
    public static RedisManager of(RedisChannel channel) {
        ConfigManager.loadConfig("redis", "config", new RedisConfig());
        return INSTANCES.computeIfAbsent(channel, current -> {
            RedisManager manager = new RedisManager(current);
            manager.connect();
            return manager;
        });
    }

    /** 关闭全部通道，供服务器关服调用。 */
    public static void closeAll() {
        INSTANCES.values().forEach(RedisManager::close);
        INSTANCES.clear();
    }

    /** 当前通道。 */
    public RedisChannel channel() {
        return channel;
    }

    /** 当前通道使用的 database 编号。 */
    public int database() {
        return channel.database();
    }

    /** 最近一次已知的可用状态；只做快速判断，不代表下一条命令一定成功。 */
    public boolean isAvailable() {
        return available && !closed;
    }

    /**
     * 注册可用性变化监听器。
     *
     * <p>参数为 true 表示从不可用恢复为可用，调用方通常在这里清理脏缓存。</p>
     */
    public void addAvailabilityListener(Consumer<Boolean> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    /** 移除监听器，避免实例被长期持有。 */
    public void removeAvailabilityListener(Consumer<Boolean> listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    // ==================== 基础命令 ====================

    /**
     * 读取字符串值。
     *
     * @return 不存在的 key 返回 null
     */
    public CompletableFuture<String> get(String key) {
        return execute(current -> current.get(key));
    }

    /**
     * 写入字符串值。
     *
     * @param ttlSeconds 过期时间，秒；小于等于 0 表示不过期
     */
    public CompletableFuture<Void> put(String key, String value, long ttlSeconds) {
        return execute(current -> ttlSeconds > 0
                ? current.setex(key, ttlSeconds, value)
                : current.set(key, value)).thenApply(ignored -> null);
    }

    /** 删除 key。 */
    public CompletableFuture<Long> del(String key) {
        return execute(current -> current.del(key));
    }

    /** 判断 key 是否存在。 */
    public CompletableFuture<Boolean> exists(String key) {
        return execute(current -> current.exists(key)).thenApply(count -> count != null && count > 0);
    }

    /** 原子自增，返回自增后的值。 */
    public CompletableFuture<Long> incr(String key) {
        return execute(current -> current.incr(key));
    }

    /** 设置 key 的过期时间，秒。 */
    public CompletableFuture<Boolean> expire(String key, long ttlSeconds) {
        return execute(current -> current.expire(key, ttlSeconds)).thenApply(applied -> Boolean.TRUE.equals(applied));
    }

    /**
     * 清空当前通道所在的 database。
     *
     * <p>只影响本通道绑定的库编号，不会波及其他通道，因此可以安全地用于
     * 缓存恢复后的整体失效。</p>
     */
    public CompletableFuture<Void> flushDatabase() {
        return execute(RedisAsyncCommands::flushdb).thenApply(ignored -> null);
    }

    /** 关闭当前通道连接；关闭后不再重连。 */
    public synchronized void close() {
        closed = true;
        available = false;
        stopHealthCheck();
        closeResources();
    }

    // ==================== 内部实现 ====================

    /**
     * 建立连接并验证可用性；失败时登记探活任务，由调度器定期重试。
     */
    private synchronized void connect() {
        if (closed) {
            return;
        }
        // 清理上一次连接失败的半成品，避免连接泄漏。
        closeResources();
        try {
            RedisClient newClient = RedisClient.create(buildUri());
            // 断线自动重建连接；断线期间命令立即失败，避免请求堆积。
            newClient.setOptions(ClientOptions.builder()
                    .autoReconnect(true)
                    .disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                    .timeoutOptions(TimeoutOptions.enabled(Duration.ofMillis(RedisConfig.timeoutMs)))
                    .build());
            StatefulRedisConnection<String, String> newConnection = newClient.connect();
            // 立即探活一次，确认不是“连上了但不可用”的假成功。
            newConnection.sync().ping();
            client = newClient;
            connection = newConnection;
            commands = newConnection.async();
            markAvailable();
        } catch (RuntimeException exception) {
            MSLogger.warn("Redis 通道 {} 连接失败，{} 秒后重试：{}",
                    channel, RedisConfig.retryIntervalSeconds, exception.getMessage());
            closeResources();
            markUnavailable();
        }
    }

    /** 构建连接参数，库编号来自通道绑定。 */
    private RedisURI buildUri() {
        RedisURI.Builder builder = RedisURI.builder()
                .withHost(RedisConfig.host)
                .withPort(RedisConfig.port)
                .withDatabase(channel.database())
                .withTimeout(Duration.ofMillis(RedisConfig.timeoutMs));
        if (RedisConfig.password != null && !RedisConfig.password.isEmpty()) {
            builder.withPassword(RedisConfig.password.toCharArray());
        }
        return builder.build();
    }

    /**
     * 统一执行入口：负责状态回写与故障识别。
     *
     * <p>成功时把通道标记回可用（触发恢复回调），连接级失败时标记不可用并启动探活。
     * 命令本身的语义错误（例如类型不匹配）只记日志，不影响可用性判断。</p>
     */
    private <T> CompletableFuture<T> execute(Function<RedisAsyncCommands<String, String>, RedisFuture<T>> action) {
        RedisAsyncCommands<String, String> current = commands;
        if (closed || current == null) {
            return CompletableFuture.failedFuture(new IllegalStateException("Redis 通道 " + channel + " 未连接"));
        }
        RedisFuture<T> future;
        try {
            future = action.apply(current);
        } catch (RuntimeException exception) {
            onCommandFailure(exception);
            return CompletableFuture.failedFuture(exception);
        }
        return future.toCompletableFuture().whenComplete((value, error) -> {
            if (error == null) {
                markAvailable();
            } else {
                onCommandFailure(error);
            }
        });
    }

    /** 命令失败后的状态处理。 */
    private void onCommandFailure(Throwable error) {
        if (closed) {
            return;
        }
        if (isConnectionFailure(error)) {
            markUnavailable();
        } else {
            MSLogger.warn("Redis 通道 {} 命令执行失败：{}", channel, unwrap(error).getMessage());
        }
    }

    /**
     * 是否为连接级故障。
     *
     * <p>只有连接级故障才改变可用性；语法错误、类型错误属于调用方问题，
     * 不应该让整个通道降级。</p>
     */
    private boolean isConnectionFailure(Throwable error) {
        Throwable cause = unwrap(error);
        if (cause instanceof RedisConnectionException || cause instanceof RedisCommandTimeoutException) {
            return true;
        }
        if (cause instanceof RedisException) {
            StatefulRedisConnection<String, String> current = connection;
            return current == null || !current.isOpen();
        }
        return false;
    }

    /** 标记可用；只在状态真正翻转时通知监听器。 */
    private void markAvailable() {
        boolean recovered;
        synchronized (this) {
            recovered = !available;
            available = true;
        }
        if (recovered) {
            stopHealthCheck();
            MSLogger.info("Redis 通道 {} 已可用（database={}）", channel, channel.database());
            notifyListeners(true);
        }
    }

    /** 标记不可用，并确保探活任务在跑。 */
    private void markUnavailable() {
        boolean lost;
        synchronized (this) {
            lost = available;
            available = false;
        }
        if (lost) {
            MSLogger.warn("Redis 通道 {} 不可用，相关功能降级处理", channel);
            notifyListeners(false);
        }
        ensureHealthCheck();
    }

    /** 通知监听器；单个监听器异常不能影响其他监听器。 */
    private void notifyListeners(boolean state) {
        for (Consumer<Boolean> listener : listeners) {
            try {
                listener.accept(state);
            } catch (RuntimeException exception) {
                MSLogger.error("Redis 通道 {} 可用性监听器执行失败", exception, channel);
            }
        }
    }

    /** 确保探活任务存在。 */
    private synchronized void ensureHealthCheck() {
        if (closed || healthTaskId >= 0) {
            return;
        }
        try {
            long ticks = Math.max(1, RedisConfig.retryIntervalSeconds) * TICKS_PER_SECOND;
            TimerAsyncTask task = SchedulerManager.scheduleTimer(
                    "Redis-Health-" + channel, ticks, ticks, this::healthCheck);
            healthTaskId = task.getTaskId();
        } catch (RuntimeException exception) {
            // 调度器未启动时不影响命令本身，只是失去自动恢复能力。
            MSLogger.warn("Redis 通道 {} 探活任务注册失败：{}", channel, exception.getMessage());
        }
    }

    /** 停止探活任务。 */
    private synchronized void stopHealthCheck() {
        if (healthTaskId < 0) {
            return;
        }
        SchedulerManager.cancelTask(healthTaskId);
        healthTaskId = -1L;
    }

    /** 探活：没连接就重连，有连接就 PING 一次。 */
    private void healthCheck() {
        if (closed) {
            stopHealthCheck();
            return;
        }
        StatefulRedisConnection<String, String> current = connection;
        if (current == null || !current.isOpen()) {
            connect();
            return;
        }
        current.async().ping().toCompletableFuture().whenComplete((value, error) -> {
            if (error == null) {
                markAvailable();
            }
        });
    }

    /** 释放连接资源，保留探活任务由调用方决定。 */
    private void closeResources() {
        StatefulRedisConnection<String, String> oldConnection = connection;
        RedisClient oldClient = client;
        connection = null;
        commands = null;
        client = null;
        if (oldConnection != null) {
            try {
                oldConnection.close();
            } catch (RuntimeException exception) {
                MSLogger.warn("Redis 通道 {} 连接关闭失败：{}", channel, exception.getMessage());
            }
        }
        if (oldClient != null) {
            try {
                oldClient.shutdown();
            } catch (RuntimeException exception) {
                MSLogger.warn("Redis 通道 {} 客户端关闭失败：{}", channel, exception.getMessage());
            }
        }
    }

    /** 剥掉 CompletableFuture 包装，拿到真实异常。 */
    private static Throwable unwrap(Throwable error) {
        Throwable current = error;
        while (current instanceof CompletionException && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
