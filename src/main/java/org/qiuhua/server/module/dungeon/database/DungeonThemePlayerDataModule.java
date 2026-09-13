package org.qiuhua.server.module.dungeon.database;

import com.google.gson.reflect.TypeToken;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.dungeon.DungeonManager;
import org.qiuhua.server.module.dungeon.data.DungeonThemePlayerData;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class DungeonThemePlayerDataModule extends AbstractDataModule<Map<String, DungeonThemePlayerData>> {
    public DungeonThemePlayerDataModule(){
        super(null);
    }

    @Override
    public String getModuleId(){
        return "DUNGEON_THEME_PLAYER";
    }

    @Override
    protected String cacheKey(String playerUuid){
        return "dungeon_theme:" + playerUuid;
    }

    @Override
    public void createTable() throws SQLException{
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS dungeon_theme_player_data (" +
                "player_uuid VARCHAR(36) NOT NULL," +
                "theme_id VARCHAR(255) NOT NULL," +
                "depth INT NOT NULL," +
                "period VARCHAR(64) NOT NULL," +
                "period_clears INT NOT NULL," +
                "total_clears INT NOT NULL," +
                "total_attempts INT NOT NULL," +
                "recent_records TEXT NOT NULL," +
                "UNIQUE(player_uuid, theme_id)" +
                ")");
    }

    @Override
    public CompletableFuture<Map<String, DungeonThemePlayerData>> loadData(RPGPlayer player){
        return CompletableFuture.supplyAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                return loadDataWithConnection(player, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, Map<String, DungeonThemePlayerData> data){
        return CompletableFuture.runAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                saveDataWithConnection(player, data, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    @Override
    public CompletableFuture<Void> deleteData(RPGPlayer player){
        return CompletableFuture.runAsync(() -> {
            String playerUuid = player.getUuid().toString();
            if(cacheManager.isRedisEnabled()){
                try{
                    cacheManager.removeRedis(cacheKey(playerUuid)).join();
                }catch(Exception exception){
                    throw new RuntimeException(exception);
                }
            }
            try(Connection connection = sqlDataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement("DELETE FROM dungeon_theme_player_data WHERE player_uuid = ?")){
                statement.setString(1, playerUuid);
                statement.executeUpdate();
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    @Override
    public Map<String, DungeonThemePlayerData> loadDataSync(RPGPlayer player, Connection connection) throws SQLException{
        Map<String, DungeonThemePlayerData> data = new HashMap<>();
        try(PreparedStatement statement = connection.prepareStatement("SELECT * FROM dungeon_theme_player_data WHERE player_uuid = ?")){
            statement.setString(1, player.getUuid().toString());
            try(ResultSet result = statement.executeQuery()){
                while(result.next()){
                    List<UUID> records = GSON.fromJson(result.getString("recent_records"), new TypeToken<List<UUID>>(){}.getType());
                    data.put(result.getString("theme_id"), new DungeonThemePlayerData(
                            result.getString("theme_id"), result.getInt("depth"), result.getString("period"),
                            result.getInt("period_clears"), result.getInt("total_clears"),
                            result.getInt("total_attempts"), records));
                }
            }
        }
        return data.isEmpty() ? null : data;
    }

    @Override
    public void saveDataSync(RPGPlayer player, Map<String, DungeonThemePlayerData> data, Connection connection) throws SQLException{
        String sql = SqlDialect.buildUpsert("dungeon_theme_player_data",
                List.of("player_uuid", "theme_id", "depth", "period", "period_clears", "total_clears", "total_attempts", "recent_records"),
                List.of("player_uuid", "theme_id"),
                List.of("depth", "period", "period_clears", "total_clears", "total_attempts", "recent_records"),
                sqlDataSource.getType());
        try(PreparedStatement statement = connection.prepareStatement(sql)){
            for(DungeonThemePlayerData value : data.values()){
                statement.setString(1, player.getUuid().toString());
                statement.setString(2, value.getThemId());
                statement.setInt(3, value.getDepth());
                statement.setString(4, value.getPeriod());
                statement.setInt(5, value.getPeriodClears());
                statement.setInt(6, value.getTotalClears());
                statement.setInt(7, value.getTotalAttempts());
                statement.setString(8, GSON.toJson(value.getDungeonRecords()));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    @Override
    public Map<String, DungeonThemePlayerData> extractData(RPGPlayer player){
        return new HashMap<>(player.getDungeonThemeDataMap());
    }

    @Override
    public void applyData(RPGPlayer player, Map<String, DungeonThemePlayerData> data){
        if(data == null) return;
        player.scheduler().scheduleNextTick(() -> {
            data.forEach((themeId, value) -> {
                if(DungeonManager.themeMap.containsKey(themeId)) player.getDungeonThemeDataMap().put(themeId, value);
            });
        });
    }

    @Override
    protected String serializeForCache(Map<String, DungeonThemePlayerData> data){
        Map<String, ThemeData> cacheData = new HashMap<>();
        data.forEach((themeId, value) -> cacheData.put(themeId, ThemeData.from(value)));
        return GSON.toJson(cacheData);
    }

    @Override
    protected Map<String, DungeonThemePlayerData> deserializeFromCache(String json){
        Map<String, ThemeData> cacheData = GSON.fromJson(json, new TypeToken<Map<String, ThemeData>>(){}.getType());
        Map<String, DungeonThemePlayerData> data = new HashMap<>();
        cacheData.forEach((themeId, value) -> data.put(themeId, value.toData(themeId)));
        return data;
    }

    private static class ThemeData{
        private int depth;
        private String period;
        private int periodClears;
        private int totalClears;
        private int totalAttempts;
        private List<UUID> recentRecords;

        private static ThemeData from(DungeonThemePlayerData data){
            ThemeData value = new ThemeData();
            value.depth = data.getDepth();
            value.period = data.getPeriod();
            value.periodClears = data.getPeriodClears();
            value.totalClears = data.getTotalClears();
            value.totalAttempts = data.getTotalAttempts();
            value.recentRecords = data.getDungeonRecords();
            return value;
        }

        private DungeonThemePlayerData toData(String themeId){
            return new DungeonThemePlayerData(themeId, depth, period, periodClears, totalClears, totalAttempts, recentRecords);
        }
    }
}
