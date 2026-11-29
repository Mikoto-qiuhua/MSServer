package org.qiuhua.server.module.itemspace.database;

import com.google.gson.reflect.TypeToken;
import lombok.Getter;
import net.minestom.server.item.ItemStack;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.itemlib.ItemSerializer;
import org.qiuhua.server.module.itemspace.ItemSpaceData;
import org.qiuhua.server.module.itemspace.config.ItemSpaceConfigData;
import org.qiuhua.server.module.itemspace.config.ItemSpaceFileConfig;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * 物品空间模块数据访问，继承新框架 {@link AbstractDataModule}。
 * 每个玩家拥有多个空间，数据以 {@code Map<UUID, ItemSpaceData>} 形式存储。
 * 物品字段使用 {@link ItemSpaceDataCache} 作为中间序列化格式。
 */
public class ItemSpaceDataModule extends AbstractDataModule<Map<UUID, ItemSpaceData>> {

    public ItemSpaceDataModule() {
        super(null);
    }

    @Override
    public String getModuleId() {
        return "ITEM_SPACE";
    }

    @Override
    protected String cacheKey(String playerUuid) {
        return "item_space:" + playerUuid;
    }

    /**
     * 创建物品空间数据表。
     * @throws SQLException 建表失败
     */
    @Override
    public void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS item_space (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "config_name VARCHAR(255) NOT NULL," +
                "space_uuid VARCHAR(36) NOT NULL," +
                "space_name VARCHAR(255) NOT NULL," +
                "is_auto_pickup BOOLEAN NOT NULL," +
                "order_index INT NOT NULL," +
                "items LONGTEXT NOT NULL," +
                "conditions LONGTEXT NOT NULL," +
                "UNIQUE(player_uuid, space_uuid)" +
                ")";
        sqlDataSource.executeCreateTable(sql);
    }

    /**
     * 异步加载物品空间数据，优先 Redis，未命中查 SQL 并回填。
     * @param player 目标玩家
     * @return 物品空间数据 Map
     */
    @Override
    public CompletableFuture<Map<UUID, ItemSpaceData>> loadData(RPGPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                Map<UUID, ItemSpaceData> data = loadDataWithConnection(player, connection);
                return data != null ? data : new LinkedHashMap<>();
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 异步保存物品空间数据，先写 Redis 再写 SQL。
     * @param player 目标玩家
     * @param data Map<UUID, ItemSpaceData>
     * @return 保存完成 future
     */
    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, Map<UUID, ItemSpaceData> data) {
        return CompletableFuture.runAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                saveDataWithConnection(player, data, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 异步删除物品空间数据。
     * @param player 目标玩家
     * @return 删除完成 future
     */
    @Override
    public CompletableFuture<Void> deleteData(RPGPlayer player) {
        return CompletableFuture.runAsync(() -> {
            String playerUuid = player.getUuid().toString();
            if(cacheManager.isRedisEnabled()){
                try{
                    cacheManager.removeRedis(cacheKey(playerUuid)).join();
                }catch(Exception exception){
                    throw new RuntimeException(exception);
                }
            }
            try(Connection connection = sqlDataSource.getConnection()){
                String sql = "DELETE FROM item_space WHERE player_uuid = ?";
                try(PreparedStatement pstmt = connection.prepareStatement(sql)){
                    pstmt.setString(1, playerUuid);
                    pstmt.executeUpdate();
                }
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 使用指定连接同步加载物品空间数据。
     * @param player 目标玩家
     * @param connection JDBC 连接
     * @return Map<UUID, ItemSpaceData>
     * @throws SQLException 查询失败
     */
    @Override
    public Map<UUID, ItemSpaceData> loadDataSync(RPGPlayer player, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        String sql = "SELECT * FROM item_space WHERE player_uuid = ? ORDER BY order_index ASC";
        try(PreparedStatement pstmt = connection.prepareStatement(sql)){
            pstmt.setString(1, playerUuid);
            try(ResultSet rs = pstmt.executeQuery()){
                Map<UUID, ItemSpaceData> result = new LinkedHashMap<>();
                int totalLoaded = 0;
                while(rs.next()){
                    ItemSpaceDataCache cache = new ItemSpaceDataCache(
                            playerUuid,
                            rs.getString("space_uuid"),
                            rs.getString("config_name"),
                            rs.getString("space_name"),
                            rs.getBoolean("is_auto_pickup"),
                            GSON.fromJson(rs.getString("conditions"), new TypeToken<List<String>>(){}.getType()),
                            GSON.fromJson(rs.getString("items"), new TypeToken<Map<Integer, String>>(){}.getType())
                    );
                    ItemSpaceData itemSpaceData = cacheToItemSpaceData(cache);
                    if(itemSpaceData != null){
                        result.put(itemSpaceData.getSpaceUUID(), itemSpaceData);
                        totalLoaded++;
                    }else {
                        MSLogger.warn(player, "物品空间 {} 配置 {} 未找到，跳过加载", cache.getSpaceUUID(), cache.getConfigName());
                    }
                }
                return result;
            }
        }
    }

    /**
     * 使用指定连接同步保存物品空间数据，先删除旧数据再批量插入。
     * @param player 目标玩家
     * @param data Map<UUID, ItemSpaceData>
     * @param connection JDBC 连接
     * @throws SQLException 保存失败
     */
    @Override
    public void saveDataSync(RPGPlayer player, Map<UUID, ItemSpaceData> data, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        // 先删除旧数据，确保已删除的空间不会残留
        try(PreparedStatement deleteStmt = connection.prepareStatement("DELETE FROM item_space WHERE player_uuid = ?")){
            deleteStmt.setString(1, playerUuid);
            deleteStmt.executeUpdate();
        }
        if(data == null || data.isEmpty()) return;
        String sql = "INSERT INTO item_space " +
                "(player_uuid, config_name, space_uuid, space_name, " +
                "is_auto_pickup, order_index, items, conditions) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try(PreparedStatement pstmt = connection.prepareStatement(sql)){
            int orderIndex = 0;
            for(ItemSpaceData itemSpaceData : data.values()){
                ItemSpaceDataCache cache = new ItemSpaceDataCache(itemSpaceData);
                pstmt.setString(1, playerUuid);
                pstmt.setString(2, cache.getConfigName());
                pstmt.setString(3, cache.getSpaceUUID());
                pstmt.setString(4, cache.getSpaceName());
                pstmt.setBoolean(5, cache.isAutoPickup());
                pstmt.setInt(6, orderIndex);
                pstmt.setString(7, GSON.toJson(cache.getItems()));
                pstmt.setString(8, GSON.toJson(cache.getEnableItemConditionList()));
                pstmt.addBatch();
                orderIndex++;
            }
            pstmt.executeBatch();
        }
    }

    /**
     * 将物品空间数据序列化为缓存 JSON。
     * 使用 {@link ItemSpaceDataCache} 列表作为中间格式。
     * @param data Map<UUID, ItemSpaceData>
     * @return JSON 字符串
     */
    @Override
    protected String serializeForCache(Map<UUID, ItemSpaceData> data) {
        if(data == null || data.isEmpty()) return "[]";
        List<ItemSpaceDataCache> cacheList = new ArrayList<>();
        for(ItemSpaceData itemSpaceData : data.values()) cacheList.add(new ItemSpaceDataCache(itemSpaceData));
        return GSON.toJson(cacheList);
    }

    /**
     * 将缓存 JSON 反序列化为物品空间数据。
     * @param json JSON 字符串
     * @return Map<UUID, ItemSpaceData>
     */
    @Override
    protected Map<UUID, ItemSpaceData> deserializeFromCache(String json) {
        if(json == null || json.isEmpty() || "[]".equals(json)) return null;
        List<ItemSpaceDataCache> cacheList = GSON.fromJson(json, new TypeToken<List<ItemSpaceDataCache>>(){}.getType());
        Map<UUID, ItemSpaceData> result = new LinkedHashMap<>();
        for(ItemSpaceDataCache cache : cacheList){
            ItemSpaceData itemSpaceData = cacheToItemSpaceData(cache);
            if(itemSpaceData != null) result.put(itemSpaceData.getSpaceUUID(), itemSpaceData);
        }
        return result;
    }

    /**
     * 从缓存对象还原为 ItemSpaceData。
     * @param cache 缓存对象
     * @return 还原后的数据，配置不存在时返回 null
     */
    private ItemSpaceData cacheToItemSpaceData(ItemSpaceDataCache cache) {
        ItemSpaceConfigData config = ItemSpaceFileConfig.allItemSpaceConfig.get(cache.getConfigName());
        if(config == null) return null;
        return new ItemSpaceData(config,
                UUID.fromString(cache.getSpaceUUID()),
                UUID.fromString(cache.getPlayerUUID()),
                cache.getSpaceName(),
                cache.isAutoPickup(),
                cache.getEnableItemConditionList(),
                cache.getItems());
    }

    /**
     * 从玩家对象提取物品空间数据。
     * @param player 目标玩家
     * @return Map<UUID, ItemSpaceData>
     */
    @Override
    public Map<UUID, ItemSpaceData> extractData(RPGPlayer player) {
        return new LinkedHashMap<>(player.getItemSpaceMap());
    }

    /**
     * 将物品空间数据应用到玩家对象。
     * @param player 目标玩家
     * @param data Map<UUID, ItemSpaceData>
     */
    @Override
    public void applyData(RPGPlayer player, Map<UUID, ItemSpaceData> data) {
        if(data != null) player.getItemSpaceMap().putAll(data);
    }

    /**
     * 物品空间数据缓存中间格式，用于序列化/反序列化。
     */
    public static class ItemSpaceDataCache {

        @Getter
        private final String playerUUID;

        @Getter
        private final String spaceUUID;

        @Getter
        private final String configName;

        @Getter
        private final String spaceName;

        @Getter
        private final boolean autoPickup;

        @Getter
        private final List<String> enableItemConditionList;

        @Getter
        private final Map<Integer, String> items = new HashMap<>();

        public ItemSpaceDataCache(ItemSpaceData itemSpaceData) {
            this.playerUUID = itemSpaceData.getPlayerUUID().toString();
            this.spaceUUID = itemSpaceData.getSpaceUUID().toString();
            this.configName = itemSpaceData.getItemSpaceConfigData().getId();
            this.spaceName = itemSpaceData.getSpaceName();
            this.autoPickup = itemSpaceData.isAutoPickup();
            this.enableItemConditionList = new ArrayList<>(itemSpaceData.getEnableItemConditionList());
            itemSpaceData.getItemMap().keySet().forEach(slotId -> {
                ItemStack itemStack = itemSpaceData.getSlotItem(slotId);
                if(itemStack != null){
                    items.put(slotId, ItemSerializer.serialize(itemStack, null));
                }
            });
        }

        public ItemSpaceDataCache(String playerUUID, String spaceUUID, String configName, String spaceName, boolean autoPickup, List<String> enableItemConditionList, Map<Integer, String> items){
            this.playerUUID = playerUUID;
            this.spaceUUID = spaceUUID;
            this.configName = configName;
            this.spaceName = spaceName;
            this.autoPickup = autoPickup;
            this.enableItemConditionList = enableItemConditionList;
            this.items.putAll(items);
        }
    }

}