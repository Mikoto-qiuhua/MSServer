package org.qiuhua.server.module.player.database;

import com.google.gson.reflect.TypeToken;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.base.player.slot.AbstractSlotData;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.module.player.data.PlayerData;
import org.qiuhua.server.module.player.level.LevelData;
import org.qiuhua.server.module.player.ui.PlayerMainHUD;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 玩家核心数据模块，负责等级数据、槽位数据和生命值的 Redis 与 SQL 持久化。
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
    public void createTable() throws SQLException {
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS player_data (" +
                "player_uuid VARCHAR(36) NOT NULL," +
                "level_data LONGTEXT NOT NULL," +
                "slot_data LONGTEXT NOT NULL," +
                "inventory_data LONGTEXT NOT NULL," +
                "health FLOAT NOT NULL," +
                "magic DOUBLE NOT NULL," +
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
        try(PreparedStatement statement = connection.prepareStatement("SELECT level_data, slot_data, inventory_data, health, magic FROM player_data WHERE player_uuid = ?")) {
            statement.setString(1, player.getUuid().toString());
            try(ResultSet result = statement.executeQuery()) {
                if(!result.next()) return null;
                Map<String, PlayerData.LevelEntry> levelDataMap = GSON.fromJson(result.getString("level_data"),
                        new TypeToken<Map<String, PlayerData.LevelEntry>>(){}.getType());
                Map<String, String> slotDataMap = GSON.fromJson(result.getString("slot_data"),
                        new TypeToken<Map<String, String>>(){}.getType());
                Map<Integer, String> inventoryDataMap = GSON.fromJson(result.getString("inventory_data"),
                        new TypeToken<Map<Integer, String>>(){}.getType());
                if(levelDataMap == null) levelDataMap = new HashMap<>();
                if(slotDataMap == null) slotDataMap = new HashMap<>();
                if(inventoryDataMap == null) inventoryDataMap = new HashMap<>();
                return new PlayerData(levelDataMap, slotDataMap, inventoryDataMap,
                        result.getFloat("health"), result.getDouble("magic"));
            }
        }
    }

    @Override
    public void saveDataSync(RPGPlayer player, PlayerData data, Connection connection) throws SQLException {
        String sql = SqlDialect.buildUpsert("player_data",
                List.of("player_uuid", "level_data", "slot_data", "inventory_data", "health", "magic"),
                List.of("player_uuid"),
                List.of("level_data", "slot_data", "inventory_data", "health", "magic"),
                sqlDataSource.getType());
        try(PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player.getUuid().toString());
            statement.setString(2, GSON.toJson(data.getLevelDataMap()));
            statement.setString(3, GSON.toJson(data.getSlotDataMap()));
            statement.setString(4, GSON.toJson(data.getInventoryDataMap()));
            statement.setFloat(5, data.getHealth());
            statement.setDouble(6, data.getMagic());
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
        return new PlayerData(levels, slots, inventory, player.getHealth(), player.getMagic());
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
        };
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