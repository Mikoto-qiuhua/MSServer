package org.qiuhua.server.module.quest.database;

import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.quest.Quest;
import org.qiuhua.server.module.quest.QuestRecord;
import org.qiuhua.server.module.quest.QuestManager;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * 玩家任务数据模块。
 *
 * <p>Redis 保存完整的 {@link QuestData} JSON，SQL 使用任务主表和条目进度表保存可查询字段。
 * 地牢任务不经过本模块，也不会进入玩家任务记录。</p>
 */
public class QuestDataModule extends AbstractDataModule<QuestData> {

    /**
     * 创建任务数据模块。
     */
    public QuestDataModule() {
        super(null);
    }

    /**
     * 获取任务模块唯一标识。
     *
     * @return 模块 ID
     */
    @Override
    public String getModuleId() {
        return "QUEST";
    }

    /**
     * 构建任务模块 Redis 键。
     *
     * @param playerUuid 玩家 UUID
     * @return Redis 键
     */
    @Override
    protected String cacheKey(String playerUuid) {
        return "quest:" + playerUuid;
    }

    /**
     * 创建任务主表和任务条目进度表。
     *
     * @throws SQLException 建表失败
     */
    @Override
    public void createTable() throws SQLException {
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS quest (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "quest_id VARCHAR(255) NOT NULL," +
                "start_time BIGINT NULL," +
                "end_time BIGINT NULL," +
                "complete_count INT NOT NULL DEFAULT 0," +
                "active BOOLEAN NOT NULL DEFAULT FALSE," +
                "data_version INT NOT NULL DEFAULT 1," +
                "updated_at BIGINT NOT NULL," +
                "UNIQUE(player_uuid, quest_id)" +
                ")");
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS quest_task_progress (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "quest_id VARCHAR(255) NOT NULL," +
                "task_key VARCHAR(255) NOT NULL," +
                "progress DOUBLE NULL," +
                "task_status VARCHAR(32) NULL," +
                "updated_at BIGINT NOT NULL," +
                "UNIQUE(player_uuid, quest_id, task_key)" +
                ")");
    }

    /**
     * 异步加载玩家任务数据。
     *
     * @param player 目标玩家
     * @return 任务数据，不存在时返回空数据
     */
    @Override
    public CompletableFuture<QuestData> loadData(RPGPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()) {
                QuestData data = loadDataWithConnection(player, connection);
                return data == null ? new QuestData() : data;
            } catch(SQLException exception) {
                MSLogger.error(player, "SQL 加载任务数据失败", exception);
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 异步保存玩家任务数据，保存顺序由基类保证为 Redis 后 SQL。
     *
     * @param player 目标玩家
     * @param data 任务数据
     * @return 保存完成 future
     */
    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, QuestData data) {
        return CompletableFuture.runAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()) {
                saveDataWithConnection(player, data, connection);
            } catch(SQLException exception) {
                MSLogger.error(player, "SQL 保存任务数据失败", exception);
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 删除玩家的 Redis、任务主表和条目进度数据。
     *
     * @param player 目标玩家
     * @return 删除完成 future
     */
    @Override
    public CompletableFuture<Void> deleteData(RPGPlayer player) {
        return CompletableFuture.runAsync(() -> {
            String playerUuid = player.getUuid().toString();
            if(cacheManager.isRedisEnabled()) {
                try {
                    cacheManager.removeRedis(cacheKey(playerUuid)).join();
                } catch(Exception exception) {
                    throw new RuntimeException(exception);
                }
            }
            try(Connection connection = sqlDataSource.getConnection()) {
                deleteSqlData(playerUuid, connection);
            } catch(SQLException exception) {
                MSLogger.error(player, "SQL 删除任务数据失败", exception);
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 使用指定连接加载任务主表和条目进度。
     *
     * @param player 目标玩家
     * @param connection JDBC 连接
     * @return 任务数据
     * @throws SQLException 查询失败
     */
    @Override
    public QuestData loadDataSync(RPGPlayer player, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        Map<String, QuestRecord> records = new LinkedHashMap<>();
        Set<String> activeQuestIds = new LinkedHashSet<>();
        try(PreparedStatement statement = connection.prepareStatement("SELECT quest_id, start_time, end_time, complete_count, active FROM quest WHERE player_uuid = ?")) {
            statement.setString(1, playerUuid);
            try(ResultSet resultSet = statement.executeQuery()) {
                while(resultSet.next()) {
                    QuestRecord record = new QuestRecord(resultSet.getString("quest_id"));
                    record.setStartTime(resultSet.getObject("start_time", Long.class));
                    record.setEndTime(resultSet.getObject("end_time", Long.class));
                    record.setCompleteCount(resultSet.getInt("complete_count"));
                    records.put(record.getQuestId(), record);
                    if(resultSet.getBoolean("active")) activeQuestIds.add(record.getQuestId());
                }
            }
        }
        try(PreparedStatement statement = connection.prepareStatement("SELECT quest_id, task_key, progress, task_status FROM quest_task_progress WHERE player_uuid = ?")) {
            statement.setString(1, playerUuid);
            try(ResultSet resultSet = statement.executeQuery()) {
                while(resultSet.next()) {
                    QuestRecord record = records.computeIfAbsent(resultSet.getString("quest_id"), QuestRecord::new);
                    String taskKey = resultSet.getString("task_key");
                    Double progress = resultSet.getObject("progress", Double.class);
                    if(progress != null) record.getTaskData().put(taskKey, progress);
                    String status = resultSet.getString("task_status");
                    if(status != null) record.getTaskStatus().put(taskKey, status);
                }
            }
        }
        return new QuestData(records, activeQuestIds);
    }

    /**
     * 使用指定连接保存任务主表和条目进度表。
     *
     * @param player 目标玩家
     * @param data 任务数据
     * @param connection JDBC 连接
     * @throws SQLException 保存失败
     */
    @Override
    public void saveDataSync(RPGPlayer player, QuestData data, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        long now = System.currentTimeMillis();
        try(PreparedStatement delete = connection.prepareStatement("DELETE FROM quest_task_progress WHERE player_uuid = ?")) {
            delete.setString(1, playerUuid);
            delete.executeUpdate();
        }
        String upsert = SqlDialect.buildUpsert("quest",
                java.util.List.of("player_uuid", "quest_id", "start_time", "end_time", "complete_count", "active", "data_version", "updated_at"),
                java.util.List.of("player_uuid", "quest_id"),
                java.util.List.of("start_time", "end_time", "complete_count", "active", "data_version", "updated_at"),
                sqlDataSource.getType());
        try(PreparedStatement statement = connection.prepareStatement(upsert)) {
            for(QuestRecord record : data.getQuestRecordMap().values()) {
                statement.setString(1, playerUuid);
                statement.setString(2, record.getQuestId());
                setNullableLong(statement, 3, record.getStartTime());
                setNullableLong(statement, 4, record.getEndTime());
                statement.setInt(5, record.getCompleteCount());
                statement.setBoolean(6, data.getActiveQuestIds().contains(record.getQuestId()));
                statement.setInt(7, data.getDataVersion());
                statement.setLong(8, now);
                statement.addBatch();
            }
            statement.executeBatch();
        }
        try(PreparedStatement statement = connection.prepareStatement("INSERT INTO quest_task_progress (player_uuid, quest_id, task_key, progress, task_status, updated_at) VALUES (?, ?, ?, ?, ?, ?)")) {
            for(QuestRecord record : data.getQuestRecordMap().values()) {
                Set<String> keys = new LinkedHashSet<>(record.getTaskData().keySet());
                keys.addAll(record.getTaskStatus().keySet());
                for(String key : keys) {
                    statement.setString(1, playerUuid);
                    statement.setString(2, record.getQuestId());
                    statement.setString(3, key);
                    Double progress = record.getTaskData().get(key);
                    if(progress == null) statement.setNull(4, java.sql.Types.DOUBLE);
                    else statement.setDouble(4, progress);
                    statement.setString(5, record.getTaskStatus().get(key));
                    statement.setLong(6, now);
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        }
    }

    /**
     * 从玩家任务容器创建独立快照，避免数据库线程直接持有玩家集合。
     *
     * @param player 目标玩家
     * @return 任务数据快照
     */
    @Override
    public QuestData extractData(RPGPlayer player) {
        Map<String, QuestRecord> records = new LinkedHashMap<>();
        player.getQuestRecordMap().forEach((questId, source) -> {
            QuestRecord copy = new QuestRecord(questId);
            copy.setStartTime(source.getStartTime());
            copy.setEndTime(source.getEndTime());
            copy.setCompleteCount(source.getCompleteCount());
            copy.restoreTaskData(new LinkedHashMap<>(source.getTaskData()));
            copy.restoreTaskStatus(new LinkedHashMap<>(source.getTaskStatus()));
            records.put(questId, copy);
        });
        return new QuestData(records, new LinkedHashSet<>(player.getQuestMap().keySet()));
    }

    /**
     * 将任务数据应用到玩家，并恢复活动任务运行实例。
     *
     * @param player 目标玩家
     * @param data 已加载任务数据
     */
    @Override
    public void applyData(RPGPlayer player, QuestData data) {
        player.getQuestRecordMap().clear();
        player.getQuestMap().clear();
        if(data == null) return;
        player.getQuestRecordMap().putAll(data.getQuestRecordMap());
        for(String questId : data.getActiveQuestIds()) {
            QuestRecord record = data.getQuestRecordMap().get(questId);
            if(record == null || !QuestManager.questTemplate.containsKey(questId)) {
                MSLogger.warn(player, "任务 {} 模板不存在，跳过恢复活动实例", questId);
                continue;
            }
            Quest quest = new Quest(player, questId, record, true);
            record.initializeMissingTasks(quest.getTasks());
            player.getQuestMap().put(questId, quest);
        }
    }

    /**
     * 序列化任务缓存。
     *
     * @param data 任务数据
     * @return JSON
     */
    @Override
    protected String serializeForCache(QuestData data) {
        return GSON.toJson(data);
    }

    /**
     * 反序列化任务缓存。
     *
     * @param json JSON
     * @return 任务数据
     */
    @Override
    protected QuestData deserializeFromCache(String json) {
        return GSON.fromJson(json, QuestData.class);
    }

    private void deleteSqlData(String playerUuid, Connection connection) throws SQLException {
        try(PreparedStatement statement = connection.prepareStatement("DELETE FROM quest_task_progress WHERE player_uuid = ?")) {
            statement.setString(1, playerUuid);
            statement.executeUpdate();
        }
        try(PreparedStatement statement = connection.prepareStatement("DELETE FROM quest WHERE player_uuid = ?")) {
            statement.setString(1, playerUuid);
            statement.executeUpdate();
        }
    }

    private void setNullableLong(PreparedStatement statement, int index, Long value) throws SQLException {
        if(value == null) statement.setNull(index, java.sql.Types.BIGINT);
        else statement.setLong(index, value);
    }
}
