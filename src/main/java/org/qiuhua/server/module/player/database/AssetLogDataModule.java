package org.qiuhua.server.module.player.database;

import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.base.transaction.AssetLogData;
import org.qiuhua.server.base.transaction.AssetOperation;
import org.qiuhua.server.base.transaction.AssetTransaction;
import org.qiuhua.server.base.transaction.Result;
import org.qiuhua.server.base.transaction.Operate;
import org.qiuhua.server.base.transaction.Shortage;
import org.qiuhua.server.base.transaction.Status;
import org.qiuhua.server.module.database.DatabaseManager;
import org.qiuhua.server.module.database.config.DatabaseType;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;

/** 将资产操作历史逐笔归档到 SQL，由操作入口主动提交。 */
public class AssetLogDataModule extends AbstractDataModule<AssetLogData> {
    /** 资产日志模块的注册 ID。 */
    public static final String MODULE_ID = "ASSET_LOG";

    private static final String INSERT_SQL = """
            INSERT INTO asset_log (transaction_id, player_uuid, player_name, created_at, status, operation_type, operation_source, operates, shortages)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String UUID_INDEX = "idx_asset_log_player_uuid";
    private static final String NAME_INDEX = "idx_asset_log_player_name";

    public AssetLogDataModule() {
        super(null, false, false);
    }

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    @Override
    public void createTable() throws SQLException {
        DatabaseType type = sqlDataSource.getType();
        String indexes = type == DatabaseType.MYSQL
                ? ",INDEX " + UUID_INDEX + " (player_uuid),INDEX " + NAME_INDEX + " (player_name)"
                : "";
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS asset_log (" +
                "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                "transaction_id VARCHAR(36) NOT NULL UNIQUE," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "player_name VARCHAR(255)," +
                "created_at DATETIME NOT NULL," +
                "status VARCHAR(32) NOT NULL," +
                "operation_type VARCHAR(16) NOT NULL," +
                "operation_source VARCHAR(32)," +
                "operates LONGTEXT NOT NULL," +
                "shortages LONGTEXT NOT NULL" +
                indexes + ")");
        if (type == DatabaseType.SQLITE) {
            try (Connection connection = sqlDataSource.getConnection();
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS " + UUID_INDEX + " ON asset_log (player_uuid)");
                statement.executeUpdate("CREATE INDEX IF NOT EXISTS " + NAME_INDEX + " ON asset_log (player_name)");
            }
        }
    }

    /** 根据已完成的操作结果生成日志，复制明细后交给数据库线程。 */
    public static void record(RPGPlayer player, AssetTransaction.Type type, AssetOperation source, Result result) {
        record(player, UUID.randomUUID(), type, source, result);
    }

    /** 使用指定事务 ID 根据已完成的操作结果生成日志。 */
    public static void record(RPGPlayer player, UUID transactionId, AssetTransaction.Type type,
                              AssetOperation source, Result result) {
        AssetLogData data = new AssetLogData(player, transactionId, type, result.status(), source);
        data.getOperate().addAll(result.operates());
        data.getShortages().addAll(result.shortages());
        record(data);
    }

    /** 提交已完成的操作日志 */
    public static void record(AssetLogData data) {
        if (DatabaseManager.getModule(MODULE_ID) instanceof AssetLogDataModule module) {
            module.saveData(null, data).whenComplete((ignored, failure) -> {
                if (failure != null) {
                    MSLogger.error("玩家 {} 资产日志写入失败", failure, data.getUuid());
                }
            });
        } else {
            MSLogger.warn("资产日志模块未注册");
        }
    }

    /** 异步保存资产日志，玩家身份直接从日志数据读取。 */
    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, AssetLogData data) {
        return CompletableFuture.runAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                saveDataWithConnection(player, data, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }


    @Override
    public void saveDataSync(RPGPlayer player, AssetLogData data, Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            statement.setString(1, data.getTransactionId().toString());
            statement.setString(2, data.getUuid().toString());
            statement.setString(3, data.getName());
            statement.setString(4, data.getCreatedAt());
            statement.setString(5, data.getStatus().name());
            statement.setString(6, data.getType().name());
            statement.setString(7, data.getAssetOperation().name());
            statement.setString(8, GSON.toJson(data.getOperate()));
            statement.setString(9, GSON.toJson(data.getShortages()));
            statement.executeUpdate();
        }
    }

    @Override
    public void saveDataWithConnection(RPGPlayer player, AssetLogData data, Connection connection) throws SQLException {
        saveDataSync(player, data, connection);
    }

    // 资产日志是独立历史记录，无需加载到玩家，也不随玩家数据删除。
    @Override
    public CompletableFuture<AssetLogData> loadData(RPGPlayer player) {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public AssetLogData loadDataSync(RPGPlayer player, Connection connection) {
        return null;
    }

    @Override
    public AssetLogData loadDataWithConnection(RPGPlayer player, Connection connection) {
        return loadDataSync(player, connection);
    }

    @Override
    public CompletableFuture<Void> deleteData(RPGPlayer player) {
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public AssetLogData extractData(RPGPlayer player) {
        return null;
    }

    @Override
    public void applyData(RPGPlayer player, AssetLogData data) {
    }

    @Override
    protected String cacheKey(String playerUuid) {
        throw new UnsupportedOperationException("资产日志仅存储于 SQL");
    }

}
