package org.qiuhua.server.module.buff.database;

import com.google.gson.reflect.TypeToken;
import org.qiuhua.server.base.buff.AbstractBuffEffect;
import org.qiuhua.server.base.buff.IBuffEffect;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.buff.AttributeBuffEffect;
import org.qiuhua.server.module.buff.data.PlayerBuffData;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 常规Buff持久化数据模块：负责 PlayerBuffData 的异步加载、保存、删除，以及重登重挂。
 * Redis 以 JSON 存储整个玩家Buff列表，本地表按字段存储并含 attributes JSON 列。
 */
public class BuffDataModule extends AbstractDataModule<PlayerBuffData> {

    public BuffDataModule() {
        super(PlayerBuffData.class); // 传入 dataClass，用于默认缓存反序列化
    }

    @Override
    public String getModuleId() {
        return "BUFF";
    }

    @Override
    protected String cacheKey(String playerUuid) {
        return "buff:" + playerUuid;
    }

    /**
     * 创建玩家Buff持久化表
     * @throws SQLException 建表失败
     */
    @Override
    public void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS player_buff (" +
                "player_uuid VARCHAR(36) NOT NULL," +
                "buff_id VARCHAR(64) NOT NULL," +
                "duration INT NOT NULL," +
                "remaining_ticks INT NOT NULL," +
                "stacks INT NOT NULL," +
                "interval_tick INT NOT NULL DEFAULT 1," +
                "max_stacks INT NOT NULL DEFAULT 1," +
                "refresh_duration BOOLEAN NOT NULL DEFAULT TRUE," +
                "attributes TEXT NOT NULL," +
                "PRIMARY KEY (player_uuid, buff_id)" +
                ")";
        sqlDataSource.executeCreateTable(sql);
    }

    /**
     * 异步加载玩家Buff数据，优先Redis未命中回落SQL并回填。
     * @param player 目标玩家
     * @return Buff数据future
     */
    @Override
    public CompletableFuture<PlayerBuffData> loadData(RPGPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                return loadDataWithConnection(player, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 异步保存玩家Buff数据，先写Redis再写SQL。
     * @param player 目标玩家
     * @param data Buff数据
     * @return 保存完成future
     */
    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, PlayerBuffData data) {
        return CompletableFuture.runAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                saveDataWithConnection(player, data, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 异步删除玩家Buff数据。
     * @param player 目标玩家
     * @return 删除完成future
     */
    @Override
    public CompletableFuture<Void> deleteData(RPGPlayer player) {
        return CompletableFuture.runAsync(() -> {
            String playerUuid = player.getUuid().toString();
            if (cacheManager.isRedisEnabled()) {
                try {
                    cacheManager.removeRedis(cacheKey(playerUuid)).join();
                } catch (Exception exception) {
                    throw new RuntimeException(exception);
                }
            }
            try(Connection connection = sqlDataSource.getConnection();
                    PreparedStatement statement = connection.prepareStatement("DELETE FROM player_buff WHERE player_uuid = ?")){
                statement.setString(1, playerUuid);
                statement.executeUpdate();
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 使用指定连接同步加载玩家Buff数据。
     * @param player 目标玩家
     * @param connection JDBC连接
     * @return Buff数据，无记录时返回null
     * @throws SQLException 查询失败
     */
    @Override
    public PlayerBuffData loadDataSync(RPGPlayer player, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        String sql = "SELECT buff_id, duration, remaining_ticks, stacks, interval_tick, max_stacks, refresh_duration, attributes " +
                "FROM player_buff WHERE player_uuid = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, playerUuid);
            try (ResultSet rs = pstmt.executeQuery()) {
                List<PlayerBuffData.BuffRecord> records = new ArrayList<>();
                while (rs.next()) {
                    PlayerBuffData.BuffRecord record = new PlayerBuffData.BuffRecord();
                    record.setBuffId(rs.getString("buff_id"));
                    record.setDuration(rs.getInt("duration"));
                    record.setRemainingTicks(rs.getInt("remaining_ticks"));
                    record.setStacks(rs.getInt("stacks"));
                    record.setInterval(rs.getInt("interval_tick"));
                    record.setMaxStacks(rs.getInt("max_stacks"));
                    record.setRefreshDuration(rs.getBoolean("refresh_duration"));
                    List<String> attributes = GSON.fromJson(rs.getString("attributes"),
                            new TypeToken<List<String>>() {
                            }.getType());
                    record.setAttributes(attributes == null ? new ArrayList<>() : attributes);
                    records.add(record);
                }
                if (records.isEmpty()) return null;
                PlayerBuffData data = new PlayerBuffData();
                data.setBuffs(records);
                return data;
            }
        }
    }

    /**
     * 使用指定连接同步保存玩家Buff数据，通过 SqlDialect.buildUpsert 生成跨数据库 UPSERT 逐条写入。
     * @param player 目标玩家
     * @param data Buff数据
     * @param connection JDBC连接
     * @throws SQLException 保存失败
     */
    @Override
    public void saveDataSync(RPGPlayer player, PlayerBuffData data, Connection connection) throws SQLException {
        if (data == null || data.getBuffs() == null) return;
        String playerUuid = player.getUuid().toString();
        List<String> insertColumns = List.of("player_uuid", "buff_id", "duration", "remaining_ticks", "stacks",
                "interval_tick", "max_stacks", "refresh_duration", "attributes");
        List<String> conflictColumns = List.of("player_uuid", "buff_id");
        List<String> updateColumns = List.of("duration", "remaining_ticks", "stacks", "interval_tick",
                "max_stacks", "refresh_duration", "attributes");
        String sql = SqlDialect.buildUpsert("player_buff", insertColumns, conflictColumns, updateColumns, sqlDataSource.getType());
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            for (PlayerBuffData.BuffRecord record : data.getBuffs()) {
                pstmt.setString(1, playerUuid);
                pstmt.setString(2, record.getBuffId());
                pstmt.setInt(3, record.getDuration());
                pstmt.setInt(4, record.getRemainingTicks());
                pstmt.setInt(5, record.getStacks());
                pstmt.setInt(6, record.getInterval());
                pstmt.setInt(7, record.getMaxStacks());
                pstmt.setBoolean(8, record.isRefreshDuration());
                pstmt.setString(9, GSON.toJson(record.getAttributes() == null ? List.of() : record.getAttributes()));
                pstmt.addBatch();
            }
            pstmt.executeBatch();
        }
    }

    /**
     * 从玩家对象提取持久化的属性Buff数据。
     * @param player 目标玩家
     * @return Buff数据，无持久化Buff时返回null
     */
    @Override
    public PlayerBuffData extractData(RPGPlayer player) {
        if (!(player instanceof IBuffEffect holder)) return null;
        List<PlayerBuffData.BuffRecord> records = new ArrayList<>();
        for (AbstractBuffEffect buff : holder.getBuffEffects().values()) {
            if (!buff.isPersist() || !(buff instanceof AttributeBuffEffect attributeBuff)) continue;
            PlayerBuffData.BuffRecord record = new PlayerBuffData.BuffRecord();
            record.setBuffId(buff.getId());
            record.setDuration(buff.getDuration());
            record.setRemainingTicks(buff.getRemainingTicks());
            record.setStacks(buff.getStacks());
            record.setInterval(buff.getInterval());
            record.setMaxStacks(buff.getMaxStacks());
            record.setRefreshDuration(buff.isRefreshDuration());
            record.setAttributes(attributeBuff.getAttributes());
            records.add(record);
        }
        if (records.isEmpty()) return null;
        PlayerBuffData data = new PlayerBuffData();
        data.setBuffs(records);
        return data;
    }

    /**
     * 将加载的数据应用到玩家对象，在玩家tick线程按剩余时长重新挂载。
     * @param player 目标玩家
     * @param data Buff数据
     */
    @Override
    public void applyData(RPGPlayer player, PlayerBuffData data) {
        if (data == null || data.getBuffs() == null) return;
        player.scheduler().scheduleNextTick(() -> restoreBuffs(player, data.getBuffs()));
    }

    /**
     * 按持久化记录在实体所属tick线程重新挂载属性Buff。
     * @param player 目标玩家
     * @param records 持久化记录列表
     */
    private void restoreBuffs(RPGPlayer player, List<PlayerBuffData.BuffRecord> records) {
        if (!(player instanceof IBuffEffect holder)) return;
        for (PlayerBuffData.BuffRecord record : records) {
            if (record == null || record.getBuffId() == null) continue;
            AttributeBuffEffect buff = new AttributeBuffEffect(player, record.getBuffId(), record.getDuration(),
                    record.getAttributes(), record.getMaxStacks(), record.getInterval(),
                    record.isRefreshDuration(), true);
            buff.setStacks(Math.max(1, Math.min(record.getStacks(), record.getMaxStacks())));
            buff.setRemainingTicks(record.getRemainingTicks());
            holder.applyBuffEffect(record.getBuffId(), buff);
        }
    }
}