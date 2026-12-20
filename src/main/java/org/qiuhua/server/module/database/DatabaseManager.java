package org.qiuhua.server.module.database;

import net.minestom.server.MinecraftServer;
import org.qiuhua.server.base.config.ConfigManager;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.database.cache.CacheManager;
import org.qiuhua.server.module.database.cache.RedisCacheImpl;
import org.qiuhua.server.module.database.config.DatabaseConfig;
import org.qiuhua.server.module.database.config.DatabaseType;
import org.qiuhua.server.module.database.event.DataLoadCompleteEvent;
import org.qiuhua.server.module.database.event.DataSaveCompleteEvent;
import org.qiuhua.server.module.database.listener.DataBaseListener;
import org.qiuhua.server.module.database.sql.MySqlDataSource;
import org.qiuhua.server.module.database.sql.SqlDataSource;
import org.qiuhua.server.module.database.sql.SqliteDataSource;
import org.qiuhua.server.module.database.ui.LoadingMainUi;
import org.qiuhua.server.module.player.PlayerState;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.database.AssetLogDataModule;
import org.qiuhua.server.utils.logger.MSLogger;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * 数据库框架的基础生命周期管理器。
 */
public class DatabaseManager {
    private static final Map<String, AbstractDataModule<?>> MODULES = new LinkedHashMap<>();
    private static SqlDataSource sqlDataSource;
    private static CacheManager cacheManager;

    /**
     * 初始化数据库框架，但不接管旧数据库管理器或旧业务监听器。
     * 该方法仅由服务器启动流程调用一次。
     */
    public static void init() {
        ConfigManager.loadConfig("database", "config", new DatabaseConfig());
        ConfigManager.loadConfig("database", "ui", new LoadingMainUi());
        SqlDataSource newSqlDataSource = DatabaseConfig.type == DatabaseType.MYSQL
                ? new MySqlDataSource()
                : new SqliteDataSource();
        CacheManager newCacheManager = null;
        try{
            newSqlDataSource.init();
            newCacheManager = new RedisCacheImpl();
            newCacheManager.init();
            sqlDataSource = newSqlDataSource;
            cacheManager = newCacheManager;
            for(AbstractDataModule<?> module : MODULES.values()) module.inject(sqlDataSource, cacheManager);
        }catch(RuntimeException exception){
            try{
                newSqlDataSource.close();
            }catch(Exception closeException){
                exception.addSuppressed(closeException);
            }
            if(newCacheManager != null){
                try{
                    newCacheManager.close();
                }catch(Exception closeException){
                    exception.addSuppressed(closeException);
                }
            }
            throw exception;
        }
        MSLogger.info("数据库初始化完成，持久化类型: {}, Redis: {}",
                DatabaseConfig.type, cacheManager.isRedisEnabled() ? "已启用" : "未启用");

        new DataBaseListener();

        if(DatabaseConfig.autoSave > 0){
            long periodTicks = DatabaseConfig.autoSave * 60L * 20L;
            SchedulerManager.scheduleTimer("数据库自动保存", periodTicks, periodTicks, () -> {
                CacheManager currentCacheManager = cacheManager;
                if(currentCacheManager != null && currentCacheManager.isRedisEnabled())
                    MSLogger.debug("Redis {}", AbstractDataModule.getHitRateStats());
                saveAllOnlinePlayers().thenAccept(v ->
                        MSLogger.debug("自动保存完成")
                ).exceptionally(ex -> {
                    MSLogger.error("自动保存失败", ex);
                    return null;
                });
            });
            MSLogger.info("数据库自动保存已启用，间隔: {} 分钟", DatabaseConfig.autoSave);
        }
        DatabaseManager.createTables();
    }

    /**
     * 注册模块并注入当前 SQL 与缓存基础设施。
     * 初始化前注册的模块会在初始化完成后统一注入，初始化后的注册会立即注入。
     *
     * @param module 数据模块
     */
    public static synchronized void register(AbstractDataModule<?> module) {
        if(module == null) throw new IllegalArgumentException("数据模块不能为 null");
        MODULES.put(module.getModuleId(), module);
        if(sqlDataSource != null) module.inject(sqlDataSource, cacheManager);
    }

    /**
     * 注入所有已注册模块并创建其数据表。
     * 建表发生在异步 SQL 业务启动前，单个模块失败不会阻止其他模块建表。
     *
     * @return 全部模块建表成功时返回 true
     */
    public static synchronized boolean createTables() {
        requireInitialized();
        boolean success = true;
        for(AbstractDataModule<?> module : MODULES.values()){
            module.inject(sqlDataSource, cacheManager);
            try{
                module.createTable();
                MSLogger.debug("模块 {} 数据表创建成功", module.getModuleId());
            }catch(SQLException | RuntimeException exception){
                success = false;
                MSLogger.error("模块 {} 数据表创建失败", exception, module.getModuleId());
            }
        }
        return success;
    }

    /**
     * 获取已注册模块。
     *
     * @param moduleId 模块标识
     * @return 对应模块，不存在时返回 null
     */
    public static synchronized AbstractDataModule<?> getModule(String moduleId) {
        return MODULES.get(moduleId);
    }

    /**
     * 获取已注册模块集合的只读视图。
     *
     * @return 模块集合
     */
    public static synchronized Collection<AbstractDataModule<?>> getModules() {
        return java.util.List.copyOf(MODULES.values());
    }

    /**
     * 按加载优先级从高到低排序的模块列表，同优先级保持注册顺序。
     *
     * @return 排序后的模块列表
     */
    private static synchronized List<AbstractDataModule<?>> sortedModules() {
        List<AbstractDataModule<?>> list = new ArrayList<>(MODULES.values());
        list.sort(Comparator.<AbstractDataModule<?>>comparingInt(AbstractDataModule::getPriority).reversed());
        return list;
    }

    /**
     * 获取当前 SQL 数据源。
     *
     * @return SQL 数据源
     */
    public static synchronized SqlDataSource getSqlDataSource() {
        requireInitialized();
        return sqlDataSource;
    }

    /**
     * 获取当前缓存管理器。
     *
     * @return 缓存管理器
     */
    public static synchronized CacheManager getCacheManager() {
        requireInitialized();
        return cacheManager;
    }

    /**
     * 使用单个连接读取启用自动读取的模块，优先 Redis 再 SQL，加载后自动应用到玩家对象。
     * @param player 目标玩家
     * @return 加载完成 future
     */
    @SuppressWarnings("unchecked")
    public static CompletableFuture<Void> loadAllData(RPGPlayer player) {
        requireInitialized();
        List<AbstractDataModule<?>> modules = sortedModules();
        return CompletableFuture.runAsync(() -> {
            try(Connection conn = sqlDataSource.getConnection()){
                for(AbstractDataModule<?> module : modules){
                    if(!module.isAutoLoad()) continue;
                    try{
                        Object data = module.loadDataWithConnection(player, conn);
                        ((AbstractDataModule<Object>) module).applyData(player, data);
                    }catch(Exception e){
                        MSLogger.error(player, "模块 {} 加载数据失败", e, module.getModuleId());
                        throw new CompletionException(e);
                    }
                }
            }catch(SQLException e){
                MSLogger.error(player, "获取连接失败，无法加载玩家数据", e);
                throw new RuntimeException(e);
            }
        }, SchedulerManager.getAsyncExecutor()).thenRun(() -> {
            player.scheduler().scheduleNextTick(() -> {
                if(!player.isOnline()) return;
                MinecraftServer.getGlobalEventHandler().call(new DataLoadCompleteEvent(player));
            });
        });
    }

    /**
     * 使用单个连接保存启用自动保存的模块数据，先写 Redis 再写 SQL。
     * 内部从玩家对象自动提取各模块数据。
     * @param player 目标玩家
     * @return 保存完成 future
     */
    @SuppressWarnings("unchecked")
    public static CompletableFuture<Void> saveAllData(RPGPlayer player) {
        requireInitialized();
        List<AbstractDataModule<?>> modules = sortedModules();
        return CompletableFuture.runAsync(() -> {
            if(player.getPlayerState() != PlayerState.Ready){
                throw new IllegalStateException("PLAYER_NOT_READY");
            }
            try(Connection conn = sqlDataSource.getConnection()){
                for(AbstractDataModule<?> module : modules){
                    if(!module.isAutoSave()) continue;
                    try{
                        Object data = module.extractData(player);
                        if(data == null) continue;
                        ((AbstractDataModule<Object>) module).saveDataWithConnection(player, data, conn);
                    }catch(Exception e){
                        MSLogger.error(player, "模块 {} 保存玩家数据失败", e, module.getModuleId());
                        throw new CompletionException(e);
                    }
                }
            }catch(SQLException e){
                MSLogger.error(player, "获取连接失败，无法保存玩家数据", e);
                throw new RuntimeException(e);
            }
        }, SchedulerManager.getAsyncExecutor()).thenRun(() -> {
            player.scheduler().scheduleNextTick(() -> {
                MinecraftServer.getGlobalEventHandler().call(new DataSaveCompleteEvent(player));
            });
        });
    }

    /**
     * 按玩家数量多线程并行保存在线玩家数据，用于服务器关闭和定时保存。
     * @return 全部保存完成 future
     */
    public static CompletableFuture<Void> saveAllOnlinePlayers() {
        requireInitialized();
        List<RPGPlayer> onlinePlayers = MinecraftServer.getConnectionManager().getOnlinePlayers().stream()
                .filter(p -> p instanceof RPGPlayer)
                .map(p -> (RPGPlayer) p)
                .filter(p -> p.getPlayerState() == PlayerState.Ready)
                .toList();
        if(onlinePlayers.isEmpty()) return CompletableFuture.completedFuture(null);

        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for(RPGPlayer player : onlinePlayers) futures.add(saveAllData(player));
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    /**
     * 保存所有在线玩家数据并关闭数据库资源。
     * 调用方应确保在所有后续数据库任务完成后调用此方法。
     */
    public static void shutdown() {
        try{
            List<RPGPlayer> onlinePlayers = MinecraftServer.getConnectionManager().getOnlinePlayers().stream()
                    .filter(p -> p instanceof RPGPlayer)
                    .map(p -> (RPGPlayer) p)
                    .filter(p -> p.getPlayerState() == PlayerState.Ready)
                    .toList();
            if(!onlinePlayers.isEmpty()){
                MSLogger.info("开始保存 {} 名在线玩家数据", onlinePlayers.size());
                saveAllOnlinePlayers().join();
                MSLogger.info("在线玩家数据保存完成");
            }
        }catch(Exception e){
            MSLogger.error("保存在线玩家数据失败", e);
        }
        close();
    }

    /**
     * 关闭缓存与 SQL 连接池，并清理模块注册状态。
     * 调用方应在所有后续数据库任务完成后调用此方法。
     */
    public static synchronized void close() {
        try{
            if(cacheManager != null) cacheManager.close();
        }catch(Exception exception){
            MSLogger.error("缓存管理器关闭失败", exception);
        }
        try{
            if(sqlDataSource != null) sqlDataSource.close();
        }catch(Exception exception){
            MSLogger.error("SQL 数据源关闭失败", exception);
        }
        MODULES.clear();
        sqlDataSource = null;
        cacheManager = null;
    }

    private static void requireInitialized() {
        if(sqlDataSource == null || cacheManager == null) throw new IllegalStateException("数据库尚未初始化");
    }
}
