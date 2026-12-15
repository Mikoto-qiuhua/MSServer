package org.qiuhua.server.module.player.database;

import com.google.gson.reflect.TypeToken;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.data.PlayerData;
import org.qiuhua.server.module.player.level.LevelData;
import org.qiuhua.server.module.player.ui.PlayerMainHUD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 玩家核心数据模块，负责 Redis 与 SQL 之间的玩家快照读写。
 */
public class PlayerDataModule extends AbstractDataModule<PlayerData> {

    public PlayerDataModule() {
        super(PlayerData.class);
    }

    @Override
    public String getModuleId() {
        return "PLAYER";
    }

    /**
     * 玩家核心数据置于最后加载，确保其槽位/背包刷新等逻辑在其他模块数据就绪后执行。
     * @return 最低优先级，使该模块最后加载
     */
    @Override
    public int getPriority() {
        return Integer.MIN_VALUE;
    }

    @Override
    protected String cacheKey(String playerUuid) {
        return "player:" + playerUuid;
    }

    @Override
    protected PlayerData deserializeFromCache(String json) {
        PlayerData data = super.deserializeFromCache(json);
        // 旧缓存应回源 SQL，避免空快照覆盖已迁移的数据。
        if(data == null || data.getCurrencyDataMap() == null || data.getPersistentDataMap() == null) return null;
        return data;
    }

    @Override
    public void createTable() throws SQLException {
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS player_data (" +
                "player_uuid VARCHAR(36) NOT NULL," +
                "level_data LONGTEXT NOT NULL," +
                "slot_data LONGTEXT NOT NULL," +
                "inventory_data LONGTEXT NOT NULL," +
                "health FLOAT NOT NULL," +
                "magic DOUBLE NOT NULL," +
                "currency_data LONGTEXT NOT NULL," +
                "persistent_data LONGTEXT NOT NULL," +
                "UNIQUE(player_uuid)" +
                ")");
    }

    @Override
    public CompletableFuture<PlayerData> loadData(RPGPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()) {
                return loadDataWithConnection(player, connection);
            }catch(SQLException exception) {
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, PlayerData data) {
        return CompletableFuture.runAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()) {
                saveDataWithConnection(player, data, connection);
            }catch(SQLException exception) {
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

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
            try(Connection connection = sqlDataSource.getConnection();
                    PreparedStatement statement = connection.prepareStatement("DELETE FROM player_data WHERE player_uuid = ?")) {
                statement.setString(1, playerUuid);
                statement.executeUpdate();
            }catch(SQLException exception) {
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    @Override
    public PlayerData loadDataSync(RPGPlayer player, Connection connection) throws SQLException {
        try(PreparedStatement statement = connection.prepareStatement(
                "SELECT level_data, slot_data, inventory_data, health, magic, currency_data, persistent_data FROM player_data WHERE player_uuid = ?")) {
            statement.setString(1, player.getUuid().toString());
            try(ResultSet result = statement.executeQuery()) {
                if(!result.next()) return null;
                Map<String, PlayerData.LevelEntry> levelDataMap = GSON.fromJson(result.getString("level_data"),
                        new TypeToken<Map<String, PlayerData.LevelEntry>>(){}.getType());
                Map<String, String> slotDataMap = GSON.fromJson(result.getString("slot_data"),
                        new TypeToken<Map<String, String>>(){}.getType());
                Map<Integer, String> inventoryDataMap = GSON.fromJson(result.getString("inventory_data"),
                        new TypeToken<Map<Integer, String>>(){}.getType());
                Map<String, Long> currencyDataMap = GSON.fromJson(result.getString("currency_data"),
                        new TypeToken<Map<String, Long>>(){}.getType());
                Map<String, PlayerData.PersistentEntry> persistentDataMap = GSON.fromJson(result.getString("persistent_data"),
                        new TypeToken<Map<String, PlayerData.PersistentEntry>>(){}.getType());
                if(levelDataMap == null) levelDataMap = new HashMap<>();
                if(slotDataMap == null) slotDataMap = new HashMap<>();
                if(inventoryDataMap == null) inventoryDataMap = new HashMap<>();
                if(currencyDataMap == null) currencyDataMap = new HashMap<>();
                if(persistentDataMap == null) persistentDataMap = new HashMap<>();
                return new PlayerData(levelDataMap, slotDataMap, inventoryDataMap,
                        result.getFloat("health"), result.getDouble("magic"), currencyDataMap, persistentDataMap);
            }
        }
    }

    @Override
    public void saveDataSync(RPGPlayer player, PlayerData data, Connection connection) throws SQLException {
        String sql = SqlDialect.buildUpsert("player_data",
                List.of("player_uuid", "level_data", "slot_data", "inventory_data", "health", "magic",
                        "currency_data", "persistent_data"),
                List.of("player_uuid"),
                List.of("level_data", "slot_data", "inventory_data", "health", "magic", "currency_data", "persistent_data"),
                sqlDataSource.getType());
        try(PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player.getUuid().toString());
            statement.setString(2, GSON.toJson(data.getLevelDataMap()));
            statement.setString(3, GSON.toJson(data.getSlotDataMap()));
            statement.setString(4, GSON.toJson(data.getInventoryDataMap()));
            statement.setFloat(5, data.getHealth());
            statement.setDouble(6, data.getMagic());
            statement.setString(7, GSON.toJson(data.getCurrencyDataMap()));
            statement.setString(8, GSON.toJson(data.getPersistentDataMap()));
            statement.executeUpdate();
        }
    }

    @Override
    public PlayerData extractData(RPGPlayer player) {
        Map<String, PlayerData.LevelEntry> levels = new HashMap<>();
        player.getLevelDataMap().forEach((id, data) -> {
            levels.put(id, new PlayerData.LevelEntry(id, data.getLevel(), data.getExp()));
        });
        Map<String, String> slots = new HashMap<>();
        player.getSlotDataMap().forEach((id, slot) -> {
            if(!slot.getItemStack().isAir()) {
                slots.put(id, ItemSerializer.serialize(slot.getItemStack(), null));
            }
        });
        Map<Integer, String> inventory = new HashMap<>();
        for(int slot = 0; slot < player.getInventory().getInnerSize(); slot++){
            if(player.getMappedInventorySlots().contains(slot)) continue;
            ItemStack item = player.getInventory().getItemStack(slot);
            if(!item.isAir()) inventory.put(slot, ItemSerializer.serialize(item, null));
        }
        Map<String, Long> currencies = new HashMap<>(player.getCurrencyData().getCurrencyMap());
        Map<String, PlayerData.PersistentEntry> persistentData = new HashMap<>();
        player.getPersistentData().snapshot().forEach((key, value) ->
                persistentData.put(key, PlayerData.PersistentEntry.fromValue(value)));
        return new PlayerData(levels, slots, inventory, player.getHealth(), player.getMagic(), currencies, persistentData);
    }

    @Override
    public void applyData(RPGPlayer player, PlayerData data) {
        if(data == null) {
            player.refreshSlotLocks();
            player.refreshMappedInventorySlots();
            player.refreshLevelDisplay();
            player.updateAttribute();
            player.heal();
            PlayerMainHUD.sendSkillSlotDataPacket(player);
            return;
        }
        if(data.getPersistentDataMap() != null) {
            Map<String, Object> values = new HashMap<>();
            data.getPersistentDataMap().forEach((key, entry) -> values.put(key, entry.toValue()));
            player.getPersistentData().restoreSnapshot(values);
        }
        if(data.getCurrencyDataMap() != null) {
            player.getCurrencyData().getCurrencyMap().putAll(data.getCurrencyDataMap());
        }
        if(data.getLevelDataMap() != null) {
            data.getLevelDataMap().forEach((id, entry) -> {
                LevelData levelData = player.getLevelDataMap().get(id);
                if(levelData != null) {
                    levelData.setState(entry.getLevel(), entry.getExp());
                }
            });
        }
        if(data.getSlotDataMap() != null) {
            data.getSlotDataMap().forEach((id, serialized) -> {
                AbstractSlotData slot = player.getSlotDataMap().get(id);
                if(slot != null) {
                    ItemStack item = ItemSerializer.deserialize(serialized, player);
                    if(item != null && !item.isAir()) slot.put(item);
                }
            });
        }
        if(data.getInventoryDataMap() != null) {
            data.getInventoryDataMap().forEach((slot, serialized) -> {
                if(slot < 0 || slot >= player.getInventory().getInnerSize()) return;
                if(player.getMappedInventorySlots().contains(slot)) return;
                ItemStack item = ItemSerializer.deserialize(serialized, player);
                if(item != null && !item.isAir()) player.getInventory().setItemStack(slot, item);
            });
        }

        player.refreshSlotLocks();
        player.refreshMappedInventorySlots();
        player.refreshLevelDisplay();
        player.updateAttribute();
        player.setHealth(data.getHealth());
        player.setMagic(data.getMagic());
        PlayerMainHUD.sendSkillSlotDataPacket(player);
    }
}