package org.qiuhua.server.module.permission.database;

import org.qiuhua.server.base.config.ServerConfig;
import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.permission.PermissionManager;
import org.qiuhua.server.module.permission.data.PermissionData;
import org.qiuhua.server.module.permission.model.Node;
import org.qiuhua.server.module.permission.model.PermissionUser;
import org.qiuhua.server.module.player.RPGPlayer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * 权限数据模块，负责权限节点的持久化与缓存。
 *
 * <p>接入现有数据框架：登录后随其他模块一起批量加载，下线、定时保存与关服时
 * 随其他模块一起保存，Redis 缓存与 SQL 读写全部复用基类实现。</p>
 *
 * <p>权限记录以玩家 UUID 为索引，离线读写按 UUID 定位数据。</p>
 */
public final class PermissionDataModule extends AbstractDataModule<PermissionData> {

    /** 模块唯一标识。 */
    public static final String MODULE_ID = "PERMISSION";

    /** 数据表名称。 */
    private static final String TABLE = "player_permission";

    /**
     * 创建权限数据模块。
     */
    public PermissionDataModule() {
        super(PermissionData.class);
    }

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    /**
     * 权限模块优先加载，保证命令与界面在玩家就绪时已经能判定权限。
     *
     * @return 高于默认模块的优先级
     */
    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    protected String cacheKey(String playerUuid) {
        return "permission:" + playerUuid;
    }

    @Override
    public void createTable() throws SQLException {
        sqlDataSource.executeCreateTable("CREATE TABLE IF NOT EXISTS " + TABLE + " (" +
                "player_uuid VARCHAR(36) NOT NULL," +
                "nodes LONGTEXT NOT NULL," +
                "UNIQUE(player_uuid)" +
                ")");
    }

    @Override
    public CompletableFuture<PermissionData> loadData(RPGPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = sqlDataSource.getConnection()) {
                return loadDataWithConnection(player, connection);
            } catch (SQLException exception) {
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, PermissionData data) {
        return CompletableFuture.runAsync(() -> {
            try (Connection connection = sqlDataSource.getConnection()) {
                saveDataWithConnection(player, data, connection);
            } catch (SQLException exception) {
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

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
            try (Connection connection = sqlDataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM " + TABLE + " WHERE player_uuid = ?")) {
                statement.setString(1, playerUuid);
                statement.executeUpdate();
            } catch (SQLException exception) {
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    @Override
    public PermissionData loadDataSync(RPGPlayer player, Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT nodes FROM " + TABLE + " WHERE player_uuid = ?")) {
            statement.setString(1, player.getUuid().toString());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                return parse(result.getString("nodes"));
            }
        }
    }

    @Override
    public void saveDataSync(RPGPlayer player, PermissionData data, Connection connection) throws SQLException {
        String sql = SqlDialect.buildUpsert(TABLE,
                List.of("player_uuid", "nodes"),
                List.of("player_uuid"),
                List.of("nodes"),
                sqlDataSource.getType());
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player.getUuid().toString());
            statement.setString(2, serializeForCache(data));
            statement.executeUpdate();
        }
    }

    @Override
    public PermissionData extractData(RPGPlayer player) {
        PermissionUser user = player.getPermissionUser();
        // 空节点也是有效状态，必须覆盖旧记录，确保清空权限能够持久化
        return PermissionData.of(user.data().toCollection());
    }

    @Override
    public void applyData(RPGPlayer player, PermissionData data) {
        PermissionUser user = player.getPermissionUser();
        user.data().clear();

        if(data != null){
            user.data().addAll(data.toNodes());
        } else {
            //首次登录没有任何记录时自动加入默认user组，避免新玩家完全没有权限
            user.data().add(Node.builder("group.user").build());
        }
        //如果是管理员则额外添加一个管理员组
        if(ServerConfig.adminList.contains(player.getUsername())){
            user.data().add(Node.builder("group.admin").build());
        }

        //数据加载后立即解析 保证玩家进入 Ready 状态时判定结果已经就绪
        user.recalculate(PermissionManager.groupSource());
    }


    /**
     * 把 SQL 行列转换为权限数据。
     *
     * @param json 节点 JSON 列
     * @return 权限数据
     */
    private PermissionData parse(String json) {
        PermissionData data = json == null || json.isBlank()
                ? new PermissionData()
                : GSON.fromJson(json, PermissionData.class);
        if (data == null) data = new PermissionData();
        return data;
    }

    /**
     * 离线查询结果，包含玩家标识与权限数据。
     *
     * @param uniqueId 玩家唯一标识
     * @param data 权限数据
     */
    public record StoredPermission(UUID uniqueId, PermissionData data) {
    }


}
