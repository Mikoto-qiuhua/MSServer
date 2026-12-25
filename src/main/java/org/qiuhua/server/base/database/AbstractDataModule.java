package org.qiuhua.server.base.database;

import com.google.gson.Gson;
import org.qiuhua.server.module.database.cache.CacheManager;
import org.qiuhua.server.module.database.config.DatabaseConfig;
import org.qiuhua.server.module.database.sql.SqlDataSource;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 数据模块抽象基类，提供模块标识、基础设施注入和玩家数据异步接口。
 * @param <T> 模块数据类型
 */
public abstract class AbstractDataModule<T> {
    protected SqlDataSource sqlDataSource;
    protected CacheManager cacheManager;
    private final Class<T> dataClass;
    private final boolean autoLoad;
    private final boolean autoSave;
    protected static final Gson GSON = new Gson();

    /** Redis 缓存命中次数。 */
    private static final AtomicLong REDIS_HITS = new AtomicLong();
    /** Redis 缓存未命中次数。 */
    private static final AtomicLong REDIS_MISSES = new AtomicLong();


    /**
     * 创建默认参与玩家数据批量读取和保存的模块。
     * @param dataClass 数据类型，用于默认缓存反序列化；泛型擦除类型可传 null
     */
    protected AbstractDataModule(Class<T> dataClass) {
        this(dataClass, true, true);
    }

    /**
     * 创建数据模块，并声明是否参与玩家数据批量读写。
     * @param dataClass 数据类型，用于默认缓存反序列化
     * @param autoLoad 是否参与登录后的批量读取
     * @param autoSave 是否参与定时、下线和关服时的批量保存
     */
    protected AbstractDataModule(Class<T> dataClass, boolean autoLoad, boolean autoSave) {
        this.dataClass = dataClass;
        this.autoLoad = autoLoad;
        this.autoSave = autoSave;
    }

    /** 返回模块是否参与登录后的批量读取。 */
    public final boolean isAutoLoad() {
        return autoLoad;
    }

    /** 返回模块是否参与玩家数据批量保存。 */
    public final boolean isAutoSave() {
        return autoSave;
    }

    /**
     * 获取模块唯一标识。
     * @return 模块标识
     */
    public abstract String getModuleId();

    /**
     * 获取模块加载优先级，数值越大越先加载，越小越后加载。
     * 用于批量加载/保存玩家数据时对各模块进行排序，默认优先级为 0。
     * @return 加载优先级
     */
    public int getPriority() {
        return 0;
    }

    /**
     * 注入 SQL 和缓存基础设施，不执行数据库操作。
     * @param sql SQL 数据源
     * @param cache 缓存管理器
     */
    public final void inject(SqlDataSource sql, CacheManager cache) {
        sqlDataSource = sql;
        cacheManager = cache;
    }

    /**
     * 创建模块所需数据表。
     * @throws SQLException 建表失败
     */
    public abstract void createTable() throws SQLException;

    /**
     * 异步加载玩家数据。
     * @param player 目标玩家
     * @return 数据 future，不存在时结果为 null
     */
    public abstract CompletableFuture<T> loadData(RPGPlayer player);

    /**
     * 异步保存玩家数据。
     * @param player 目标玩家
     * @param data 模块数据
     * @return 保存完成 future
     */
    public abstract CompletableFuture<Void> saveData(RPGPlayer player, T data);

    /**
     * 异步删除玩家数据。
     * @param player 目标玩家
     * @return 删除完成 future
     */
    public abstract CompletableFuture<Void> deleteData(RPGPlayer player);

    /**
     * 使用指定连接同步加载数据，供后续批量调度器使用。
     * @param player 目标玩家
     * @param connection JDBC 连接，由调用方管理生命周期
     * @return 数据对象
     * @throws SQLException 查询失败
     */
    public abstract T loadDataSync(RPGPlayer player, Connection connection) throws SQLException;

    /**
     * 使用指定连接同步保存数据，供后续批量调度器使用。
     * @param player 目标玩家
     * @param data 模块数据
     * @param connection JDBC 连接，由调用方管理生命周期
     * @throws SQLException 保存失败
     */
    public abstract void saveDataSync(RPGPlayer player, T data, Connection connection) throws SQLException;

    /**
     * 从玩家对象提取模块数据，用于保存操作。
     * @param player 目标玩家
     * @return 模块数据，可能为 null
     */
    public abstract T extractData(RPGPlayer player);

    /**
     * 将加载的数据应用到玩家对象。
     * @param player 目标玩家
     * @param data 模块数据
     */
    public abstract void applyData(RPGPlayer player, T data);

    /**
     * 使用指定连接加载数据，优先 Redis 缓存，未命中查 SQL 并回填。
     * @param player 目标玩家
     * @param connection JDBC 连接，由调用方管理生命周期
     * @return 模块数据，可能为 null
     * @throws SQLException 查询失败
     */
    public T loadDataWithConnection(RPGPlayer player, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        boolean redisEnabled = cacheManager != null && cacheManager.isRedisEnabled();
        if(redisEnabled){
            try{
                String json = cacheManager.getRedis(cacheKey(playerUuid)).join();
                if(json != null){
                    T data = deserializeFromCache(json);
                    if(data != null){
                        REDIS_HITS.incrementAndGet();
                        MSLogger.debug(player, "模块 {} 从 Redis 命中数据", getModuleId());
                        return data;
                    }
                }
            }catch(Exception e){
                MSLogger.debug(player, "模块 {} Redis 读取失败", getModuleId(), e);
            }
        }
        if(redisEnabled) REDIS_MISSES.incrementAndGet();
        T data = loadDataSync(player, connection);
        if(data != null){
            MSLogger.debug(player, "模块 {} 从 SQL 读取数据", getModuleId());
        }
        if(data != null && cacheManager != null && cacheManager.isRedisEnabled()){
            try{
                cacheManager.putRedis(cacheKey(playerUuid), serializeForCache(data), cacheTtlSeconds());
            }catch(Exception e){
                MSLogger.debug(player, "模块 {} Redis 回填失败", getModuleId(), e);
            }
        }
        return data;
    }

    /**
     * 使用指定连接保存数据，先写 Redis 再写 SQL。
     * @param player 目标玩家
     * @param data 模块数据
     * @param connection JDBC 连接，由调用方管理生命周期
     * @throws SQLException 保存失败
     */
    public void saveDataWithConnection(RPGPlayer player, T data, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        if(cacheManager != null && cacheManager.isRedisEnabled()){
            try{
                cacheManager.putRedis(cacheKey(playerUuid), serializeForCache(data), cacheTtlSeconds()).join();
            }catch(Exception e){
                MSLogger.debug(player, "模块 {} Redis 保存失败，继续写入 SQL", getModuleId(), e);
            }
        }
        saveDataSync(player, data, connection);
    }

    /**
     * 构建模块的 Redis 缓存键，由各模块自行定义键格式。
     * @param playerUuid 玩家 UUID 字符串
     * @return 缓存键
     */
    protected abstract String cacheKey(String playerUuid);

    /**
     * 获取默认缓存 TTL。
     * @return TTL 秒数
     */
    protected long cacheTtlSeconds() {
        return DatabaseConfig.playerDataTtl;
    }

    /**
     * 获取 SQL 和缓存操作使用的异步执行器。
     * @return 异步执行器
     */
    protected ExecutorService asyncExecutor() {
        return SchedulerManager.getAsyncExecutor();
    }

    /**
     * 将模块数据序列化为缓存字符串。
     * @param data 模块数据
     * @return JSON 字符串
     */
    protected String serializeForCache(T data) {
        return GSON.toJson(data);
    }

    /**
     * 将缓存字符串反序列化为模块数据。
     * @param json JSON 字符串
     * @return 模块数据
     */
    protected T deserializeFromCache(String json) {
        if(dataClass == null) throw new IllegalStateException("模块必须覆写缓存反序列化方法");
        return GSON.fromJson(json, dataClass);
    }

    /**
     * 获取默认缓存数据类型。
     * @return 数据 Class，泛型擦除模块可能为 null
     */
    protected Class<T> getCacheClass() {
        return dataClass;
    }

    /**
     * 获取 Redis 缓存命中率统计信息。
     * @return 格式为 "命中率: XX.X% (命中 X / 总计 X)" 的统计字符串
     */
    public static String getHitRateStats() {
        long hits = REDIS_HITS.get();
        long misses = REDIS_MISSES.get();
        long total = hits + misses;
        if(total == 0) return "命中率: N/A (无读取记录)";
        double rate = (double) hits / total * 100;
        return String.format("命中率: %.1f%% (命中 %d / 总计 %d)", rate, hits, total);
    }





    /**
     * 读取可空的 long 字段。
     *
     * @param resultSet 查询结果
     * @param columnLabel 列标签
     * @return SQL NULL 对应 null，否则返回字段值
     * @throws SQLException 查询失败
     */
    public Long getNullableLong(ResultSet resultSet, String columnLabel) throws SQLException {
        long value = resultSet.getLong(columnLabel);
        return resultSet.wasNull() ? null : value;
    }

    /**
     * 读取可空的 double 字段。
     *
     * @param resultSet 查询结果
     * @param columnLabel 列标签
     * @return SQL NULL 对应 null，否则返回字段值
     * @throws SQLException 查询失败
     */
    public Double getNullableDouble(ResultSet resultSet, String columnLabel) throws SQLException {
        double value = resultSet.getDouble(columnLabel);
        return resultSet.wasNull() ? null : value;
    }



}
