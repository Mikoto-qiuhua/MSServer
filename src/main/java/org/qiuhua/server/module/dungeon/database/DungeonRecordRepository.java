package org.qiuhua.server.module.dungeon.database;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.database.config.DatabaseConfig;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.database.sql.SqlDataSource;
import org.qiuhua.server.module.dungeon.DungeonResult;
import org.qiuhua.server.module.dungeon.DungeonStats;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.scheduler.SchedulerManager;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import net.minestom.server.item.ItemStack;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class DungeonRecordRepository extends AbstractDataModule<DungeonStats> {

    /**
     * 创建地牢记录仓储。
     */
    public DungeonRecordRepository(){
        // 地牢对局记录按对局 UUID 读写。
        super(null, false, false);
    }

    @Override
    public String getModuleId(){
        return "DUNGEON_RECORD";
    }

    @Override
    public void createTable() throws SQLException {
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS dungeon_record (" +
                "run_id VARCHAR(36) PRIMARY KEY," +
                "template_id VARCHAR(255) NOT NULL," +
                "theme_id VARCHAR(255) NOT NULL," +
                "depth INT NOT NULL," +
                "start_time BIGINT NOT NULL," +
                "finish_time BIGINT NOT NULL," +
                "clear_duration BIGINT NOT NULL," +
                "result VARCHAR(32) NOT NULL," +
                "team_stats LONGTEXT NOT NULL," +
                "player_stats LONGTEXT NOT NULL," +
                "participating_players LONGTEXT NOT NULL," +
                "player_item_stats LONGTEXT NOT NULL" +
                ")");
    }

    @Override
    public CompletableFuture<DungeonStats> loadData(RPGPlayer player){
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, DungeonStats data){
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> deleteData(RPGPlayer player){
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public DungeonStats loadDataSync(RPGPlayer player, Connection connection){
        return null;
    }

    @Override
    public void saveDataSync(RPGPlayer player, DungeonStats data, Connection connection){
    }

    @Override
    public DungeonStats extractData(RPGPlayer player){
        return null;
    }

    @Override
    public void applyData(RPGPlayer player, DungeonStats data){
    }

    @Override
    protected String cacheKey(String runId){
        return "dungeon_record:" + runId;
    }

    /**
     * 按对局 UUID 懒加载地牢记录。
     * @param runId 对局 UUID
     * @return Redis 和 SQL 都未命中时结果为 null
     */
    public CompletableFuture<DungeonStats> load(UUID runId){
        return CompletableFuture.supplyAsync(() -> {
            String key = cacheKey(runId.toString());
            if(cacheManager != null && cacheManager.isRedisEnabled()){
                try{
                    String json = cacheManager.getRedis(key).join();
                    if(json != null){
                        DungeonStats data = deserialize(json);
                        if(data != null) return data;
                    }
                }catch(Exception exception){
                    MSLogger.debug("地牢记录 {} Redis 读取失败: {}", runId, exception.toString());
                }
            }
            try(Connection connection = sqlDataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement("SELECT * FROM dungeon_record WHERE run_id = ?")){
                statement.setString(1, runId.toString());
                try(ResultSet resultSet = statement.executeQuery()){
                    if(!resultSet.next()) return null;
                    DungeonStats data = read(resultSet);
                    if(cacheManager != null && cacheManager.isRedisEnabled()){
                        try{
                            cacheManager.putRedis(key, GSON.toJson(RecordData.from(data)), cacheTtlSeconds()).join();
                        }catch(Exception exception){
                            MSLogger.debug("地牢记录 {} Redis 回填失败，继续返回 SQL 数据: {}", runId, exception.toString());
                        }
                    }
                    return data;
                }
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, SchedulerManager.getAsyncExecutor());
    }

    /**
     * 保存地牢对局记录，先写 Redis 再写 SQL。
     * @param data 地牢记录
     * @return 保存完成 future
     */
    public CompletableFuture<Void> save(DungeonStats data){
        return CompletableFuture.runAsync(() -> {
            RecordData record = RecordData.from(data);
            String json = GSON.toJson(record);
            if(cacheManager != null && cacheManager.isRedisEnabled()){
                try{
                    cacheManager.putRedis(cacheKey(data.getUuid().toString()), json, cacheTtlSeconds()).join();
                }catch(Exception exception){
                    MSLogger.debug("地牢记录 {} Redis 保存失败，继续写入 SQL: {}", data.getUuid(), exception.toString());
                }
            }
            String upsert = SqlDialect.buildUpsert("dungeon_record",
                    List.of("run_id", "template_id", "theme_id", "depth", "start_time", "finish_time", "clear_duration", "result", "team_stats", "player_stats", "participating_players", "player_item_stats"),
                    List.of("run_id"),
                    List.of("template_id", "theme_id", "depth", "start_time", "finish_time", "clear_duration", "result", "team_stats", "player_stats", "participating_players", "player_item_stats"),
                    DatabaseConfig.type);
            try(Connection connection = sqlDataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(upsert)){
                statement.setString(1, data.getUuid().toString());
                statement.setString(2, data.getTemplateId());
                statement.setString(3, data.getThemeId());
                statement.setInt(4, data.getDepth());
                statement.setLong(5, data.getStartTime());
                statement.setLong(6, data.getFinishTime());
                statement.setLong(7, data.getClearDuration());
                statement.setString(8, data.getDungeonResult().name());
                statement.setString(9, GSON.toJson(record.teamStats));
                statement.setString(10, GSON.toJson(record.playerStats));
                statement.setString(11, GSON.toJson(record.participatingPlayers));
                statement.setString(12, GSON.toJson(record.playerItemStats));
                statement.executeUpdate();
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, SchedulerManager.getAsyncExecutor());
    }

    private DungeonStats deserialize(String json){
        RecordData record = GSON.fromJson(json, RecordData.class);
        return record == null ? null : record.toStats();
    }

    private DungeonStats read(ResultSet resultSet) throws SQLException {
        RecordData record = new RecordData();
        record.uuid = UUID.fromString(resultSet.getString("run_id"));
        record.templateId = resultSet.getString("template_id");
        record.themeId = resultSet.getString("theme_id");
        record.depth = resultSet.getInt("depth");
        record.startTime = resultSet.getLong("start_time");
        record.finishTime = resultSet.getLong("finish_time");
        record.clearDuration = resultSet.getLong("clear_duration");
        record.result = resultSet.getString("result");
        Map<?, ?> teamStats = GSON.fromJson(resultSet.getString("team_stats"), Map.class);
        if(teamStats != null) teamStats.forEach((key, value) -> {
            if(key != null && value instanceof Number number) record.teamStats.put(String.valueOf(key), number.longValue());
        });
        Map<?, ?> playerStats = GSON.fromJson(resultSet.getString("player_stats"), Map.class);
        if(playerStats != null) playerStats.forEach((playerId, values) -> {
            if(playerId == null || !(values instanceof Map<?, ?> valuesMap)) return;
            Map<String, Long> stats = new HashMap<>();
            valuesMap.forEach((key, value) -> {
                if(key != null && value instanceof Number number) stats.put(String.valueOf(key), number.longValue());
            });
            record.playerStats.put(UUID.fromString(String.valueOf(playerId)), stats);
        });
        JsonElement participatingPlayers = JsonParser.parseString(resultSet.getString("participating_players"));
        if(participatingPlayers.isJsonArray()){
            for(JsonElement element : participatingPlayers.getAsJsonArray()){
                RecordData.ParticipatingPlayer player = GSON.fromJson(element, RecordData.ParticipatingPlayer.class);
                if(player != null && player.uuid != null && player.stats != null) record.participatingPlayers.add(player);
            }
        }
        Map<?, ?> playerItemStats = GSON.fromJson(resultSet.getString("player_item_stats"), Map.class);
        if(playerItemStats != null) playerItemStats.forEach((playerId, value) -> {
            if(playerId == null || !(value instanceof List<?> serializedItems)) return;
            List<String> items = new ArrayList<>();
            for(Object serialized : serializedItems) {
                if(serialized != null) items.add(String.valueOf(serialized));
            }
            record.playerItemStats.put(UUID.fromString(String.valueOf(playerId)), items);
        });
        return record.toStats();
    }

    private static class RecordData {
        private UUID uuid;
        private String templateId;
        private String themeId;
        private int depth;
        private long startTime;
        private long finishTime;
        private long clearDuration;
        private String result;
        private Map<String, Long> teamStats = new HashMap<>();
        private Map<UUID, Map<String, Long>> playerStats = new HashMap<>();
        private List<ParticipatingPlayer> participatingPlayers = new ArrayList<>();
        private Map<UUID, List<String>> playerItemStats = new HashMap<>();

        private static RecordData from(DungeonStats data){
            RecordData record = new RecordData();
            record.uuid = data.getUuid();
            record.templateId = data.getTemplateId();
            record.themeId = data.getThemeId();
            record.depth = data.getDepth();
            record.startTime = data.getStartTime();
            record.finishTime = data.getFinishTime();
            record.clearDuration = data.getClearDuration();
            record.result = data.getDungeonResult().name();
            record.teamStats = data.getTeamStatsSnapshot();
            for(UUID playerId : data.getParticipatingPlayerMap().keySet())
                record.playerStats.put(playerId, data.getPlayerStatsSnapshot(playerId));
            if(data.getCaptainId() != null){
                DungeonStats.PlayerStats captain = data.getParticipatingPlayerMap().get(data.getCaptainId());
                if(captain != null) record.participatingPlayers.add(new ParticipatingPlayer(data.getCaptainId(), captain));
            }
            data.getParticipatingPlayerMap().forEach((playerId, player) -> {
                if(!playerId.equals(data.getCaptainId())) record.participatingPlayers.add(new ParticipatingPlayer(playerId, player));
            });
            data.getPlayerItemStatsSnapshot().forEach((playerId, items) -> record.playerItemStats.put(playerId,
                    items.stream().map(ItemSerializer::serialize).toList()));
            return record;
        }

        private DungeonStats toStats(){
            if(teamStats == null) teamStats = new HashMap<>();
            if(playerStats == null) playerStats = new HashMap<>();
            if(participatingPlayers == null) participatingPlayers = new ArrayList<>();
            if(playerItemStats == null) playerItemStats = new HashMap<>();
            Map<UUID, List<ItemStack>> items = new HashMap<>();
            playerItemStats.forEach((playerId, serialized) -> {
                if(playerId == null) return;
                List<ItemStack> itemList = new ArrayList<>();
                if(serialized != null) serialized.forEach(value -> {
                    if(value == null) return;
                    ItemStack item = ItemSerializer.deserialize(value);
                    if(item != null) itemList.add(item);
                });
                items.put(playerId, itemList);
            });
            Map<UUID, DungeonStats.PlayerStats> players = new java.util.LinkedHashMap<>();
            UUID captainId = null;
            for(ParticipatingPlayer player : participatingPlayers){
                if(player == null || player.uuid == null || player.stats == null) continue;
                if(captainId == null) captainId = player.uuid;
                players.put(player.uuid, player.stats);
            }
            DungeonStats data = new DungeonStats(uuid, templateId, themeId, depth, startTime, finishTime,
                    DungeonResult.valueOf(result), teamStats, playerStats, players, items);
            data.setCaptainId(captainId);
            return data;
        }

        private record ParticipatingPlayer(UUID uuid, DungeonStats.PlayerStats stats){
        }
    }
}
