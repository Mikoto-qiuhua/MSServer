package org.qiuhua.server.module.database.cache;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.qiuhua.server.module.database.config.DatabaseConfig;
import org.qiuhua.server.module.database.config.DatabaseType;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * 基于 Lettuce 的 Redis 字符串缓存和 Pub/Sub 实现。
 */
public class RedisCacheImpl implements CacheManager {
    private RedisClient client;
    private StatefulRedisConnection<String, String> connection;
    private StatefulRedisPubSubConnection<String, String> pubSubConnection;
    private RedisAsyncCommands<String, String> commands;
    private volatile boolean redisEnabled;
    private Executor asyncExecutor;

    /**
     * 初始化 Redis 连接和异步执行器；连接失败时降级为未启用状态。
     */
    @Override
    public void init() {
        if(DatabaseConfig.type != DatabaseType.MYSQL || !DatabaseConfig.redisEnabled) return;
        asyncExecutor = SchedulerManager.getAsyncExecutor();
        try{
            RedisURI.Builder builder = RedisURI.builder()
                    .withHost(DatabaseConfig.redisHost)
                    .withPort(DatabaseConfig.redisPort)
                    .withDatabase(DatabaseConfig.redisDatabase);
            if(DatabaseConfig.redisPassword != null && !DatabaseConfig.redisPassword.isEmpty()){
                builder.withPassword(DatabaseConfig.redisPassword.toCharArray());
            }
            client = RedisClient.create(builder.build());
            connection = client.connect();
            commands = connection.async();
            connection.sync().ping();
            pubSubConnection = client.connectPubSub();
            pubSubConnection.addListener(new RedisPubSubAdapter<>() {
                @Override
                public void message(String channel, String message) {
                    Consumer<String> handler = subscribers.get(channel);
                    if(handler != null && asyncExecutor != null) asyncExecutor.execute(() -> handler.accept(message));
                }
            });
            redisEnabled = true;
        }catch(RuntimeException exception){
            MSLogger.error("Redis 初始化失败，Redis 未启用", exception);
            closeRedisResources();
        }
    }

    private final ConcurrentHashMap<String, Consumer<String>> subscribers = new ConcurrentHashMap<>();

    /**
     * 读取 Redis 值；Redis 不可用或未命中时返回 null。
     * @param key Redis key
     * @return Redis 值或 null
     */
    @Override
    public CompletableFuture<String> getRedis(String key) {
        if(!redisEnabled || commands == null) return CompletableFuture.completedFuture(null);
        return commands.get(key).toCompletableFuture().whenComplete((value, exception) -> {
            if(exception != null) handleRedisFailure("读取", key, exception);
        });
    }

    /**
     * 写入 Redis 值并设置 TTL。
     * @param key Redis key
     * @param value Redis 值
     * @param ttlSeconds TTL 秒数
     */
    @Override
    public CompletableFuture<Void> putRedis(String key, String value, long ttlSeconds) {
        if(!redisEnabled || commands == null) return CompletableFuture.completedFuture(null);
        return (ttlSeconds > 0 ? commands.setex(key, ttlSeconds, value) : commands.set(key, value))
                .toCompletableFuture().thenAccept(result -> {})
                .whenComplete((result, exception) -> {
                    if(exception != null) handleRedisFailure("写入", key, exception);
                });
    }

    /**
     * 删除 Redis 值。
     * @param key Redis key
     */
    @Override
    public CompletableFuture<Void> removeRedis(String key) {
        if(!redisEnabled || commands == null) return CompletableFuture.completedFuture(null);
        return commands.del(key).toCompletableFuture().thenAccept(result -> {}).whenComplete((result, exception) -> {
            if(exception != null) handleRedisFailure("删除", key, exception);
        });
    }

    /**
     * 异步发布消息；Redis 未启用时直接完成。
     * @param channel 频道
     * @param message 消息
     * @return 发布 future
     */
    @Override
    public CompletableFuture<Void> publish(String channel, String message) {
        if(!redisEnabled || commands == null) return CompletableFuture.completedFuture(null);
        return commands.publish(channel, message).toCompletableFuture().thenAccept(result -> {}).whenComplete((result, exception) -> {
            if(exception != null) handleRedisFailure("发布", channel, exception);
        });
    }

    /**
     * 注册 Redis 频道订阅；Redis 未启用时忽略。
     * @param channel 频道
     * @param handler 消息处理器
     */
    @Override
    public void subscribe(String channel, Consumer<String> handler) {
        if(redisEnabled){
            subscribers.put(channel, handler);
            if(asyncExecutor != null) asyncExecutor.execute(() -> pubSubConnection.async().subscribe(channel));
        }
    }

    /**
     * 判断 Redis 是否启用。
     * @return Redis 开关
     */
    @Override
    public boolean isRedisEnabled() {
        return redisEnabled;
    }

    /**
     * 释放缓存和订阅资源。
     */
    @Override
    public synchronized void close() {
        redisEnabled = false;
        subscribers.clear();
        closeRedisResources();
    }

    private void closeRedisResources() {
        if(pubSubConnection != null) pubSubConnection.close();
        if(connection != null) connection.close();
        if(client != null) client.shutdown();
        pubSubConnection = null;
        connection = null;
        commands = null;
        client = null;
    }

    private void handleRedisFailure(String operation, String key, Throwable exception) {
        RedisClient failedClient;
        RuntimeException schedulingException = null;
        synchronized(this){
            if(!redisEnabled) return;
            redisEnabled = false;
            failedClient = client;
            if(failedClient != null && asyncExecutor != null){
                try{
                    asyncExecutor.execute(() -> {
                        try{
                            failedClient.shutdown();
                        }catch(RuntimeException closeException){
                            MSLogger.error("Redis 资源关闭失败", closeException);
                        }
                    });
                    pubSubConnection = null;
                    connection = null;
                    commands = null;
                    client = null;
                }catch(RuntimeException rejectedException){
                    schedulingException = rejectedException;
                }
            }else if(failedClient == null){
                pubSubConnection = null;
                connection = null;
                commands = null;
            }else{
                schedulingException = new IllegalStateException("Redis 异步执行器未初始化");
            }
        }
        MSLogger.error("{} Redis 缓存失败，key: {}，Redis 已禁用", exception, operation, key);
        if(schedulingException != null)
            MSLogger.error("Redis 资源关闭任务提交失败", schedulingException);
    }
}
