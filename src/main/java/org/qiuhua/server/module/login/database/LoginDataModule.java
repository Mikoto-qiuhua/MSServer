package org.qiuhua.server.module.login.database;

import org.qiuhua.server.base.database.AbstractDataModule;
import org.qiuhua.server.module.database.sql.SqlDialect;
import org.qiuhua.server.module.login.data.LoginData;
import org.qiuhua.server.module.player.RPGPlayer;
import org.qiuhua.server.utils.logger.MSLogger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;

/**
 * 登录模块数据访问，继承新框架 {@link AbstractDataModule}。
 * 负责 {@link LoginData} 的异步加载、保存和删除。
 */
public class LoginDataModule extends AbstractDataModule<LoginData> {


    public static LoginDataModule instance = null;

    public LoginDataModule() {
        // 登录数据由认证流程读取，也参与玩家数据的批量保存。
        super(LoginData.class, false, true);
        instance = this;
    }

    @Override
    public String getModuleId() {
        return "LOGIN";
    }

    @Override
    protected String cacheKey(String playerUuid) {
        return "login:" + playerUuid;
    }

    /**
     * 创建登录模块数据表。
     * @throws SQLException 建表失败
     */
    @Override
    public void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS login (" +
                "id INT PRIMARY KEY AUTO_INCREMENT," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "first_login BIGINT NOT NULL," +
                "last_time_login BIGINT NOT NULL," +
                "password VARCHAR(255) NOT NULL," +
                "UNIQUE(player_uuid)" +
                ")";
        sqlDataSource.executeCreateTable(sql);
    }

    /**
     * 异步加载登录数据，优先 Redis 缓存，未命中再查 SQL 并回填。
     * @param player 目标玩家
     * @return 登录数据 future
     */
    @Override
    public CompletableFuture<LoginData> loadData(RPGPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                return loadDataWithConnection(player, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 异步保存登录数据，先写 Redis 再写 SQL。
     * @param player 目标玩家
     * @param data 登录数据
     * @return 保存完成 future
     */
    @Override
    public CompletableFuture<Void> saveData(RPGPlayer player, LoginData data) {
        return CompletableFuture.runAsync(() -> {
            try(Connection connection = sqlDataSource.getConnection()){
                saveDataWithConnection(player, data, connection);
            }catch(SQLException exception){
                throw new RuntimeException(exception);
            }
        }, asyncExecutor());
    }

    /**
     * 异步删除登录数据。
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
                String sql = "DELETE FROM login WHERE player_uuid = ?";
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
     * 使用指定连接同步加载登录数据。
     * @param player 目标玩家
     * @param connection JDBC 连接
     * @return 登录数据
     * @throws SQLException 查询失败
     */
    @Override
    public LoginData loadDataSync(RPGPlayer player, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        String sql = "SELECT * FROM login WHERE player_uuid = ?";
        try(PreparedStatement pstmt = connection.prepareStatement(sql)){
            pstmt.setString(1, playerUuid);
            try(ResultSet rs = pstmt.executeQuery()){
                if(rs.next()){
                    LoginData loginData = new LoginData();
                    loginData.setFirstLogin(rs.getLong("first_login"));
                    loginData.setLastTimeLogin(rs.getLong("last_time_login"));
                    loginData.setPassword(rs.getString("password"));
                    return loginData;
                }
            }
        }
        return null;
    }

    /**
     * 使用指定连接同步保存登录数据。
     * @param player 目标玩家
     * @param data 登录数据
     * @param connection JDBC 连接
     * @throws SQLException 保存失败
     */
    @Override
    public void saveDataSync(RPGPlayer player, LoginData data, Connection connection) throws SQLException {
        String playerUuid = player.getUuid().toString();
        String sql = SqlDialect.buildUpsert(
                "login",
                java.util.List.of("player_uuid", "first_login", "last_time_login", "password"),
                java.util.List.of("player_uuid"),
                java.util.List.of("first_login", "last_time_login", "password"),
                sqlDataSource.getType()
        );
        try(PreparedStatement pstmt = connection.prepareStatement(sql)){
            pstmt.setString(1, playerUuid);
            pstmt.setLong(2, data.getFirstLogin() != null ? data.getFirstLogin() : 0L);
            pstmt.setLong(3, data.getLastTimeLogin() != null ? data.getLastTimeLogin() : 0L);
            pstmt.setString(4, data.getPassword() != null ? data.getPassword() : "");
            pstmt.executeUpdate();
        }
    }

    /**
     * 登录数据永久缓存，不设 TTL。
     * @return 0 表示永不过期
     */
    @Override
    protected long cacheTtlSeconds() {
        return 0;
    }

    /**
     * 从玩家对象提取登录数据。
     * @param player 目标玩家
     * @return 登录数据
     */
    @Override
    public LoginData extractData(RPGPlayer player) {
        return player.getLoginData();
    }

    /**
     * 将登录数据应用到玩家对象。
     * @param player 目标玩家
     * @param data 登录数据
     */
    @Override
    public void applyData(RPGPlayer player, LoginData data) {
        if(data == null) return;
        LoginData playerData = player.getLoginData();
        playerData.setFirstLogin(data.getFirstLogin());
        playerData.setLastTimeLogin(data.getLastTimeLogin());
        playerData.setPassword(data.getPassword());
    }
}