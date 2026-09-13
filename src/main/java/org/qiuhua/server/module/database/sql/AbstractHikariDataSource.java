package org.qiuhua.server.module.database.sql;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.qiuhua.server.utils.scheduler.SchedulerManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

/**
 * 基于 HikariCP 的 SQL 数据源公共实现，所有异步 JDBC 操作提交到异步执行器。
 */
public abstract class AbstractHikariDataSource implements SqlDataSource {
    private HikariDataSource dataSource;
    private Executor asyncExecutor;

    /**
     * 初始化 HikariCP 连接池。
     */
    @Override
    public final void init() {
        HikariConfig hikariConfig = new HikariConfig();
        configure(hikariConfig);
        asyncExecutor = SchedulerManager.getAsyncExecutor();
        if(asyncExecutor == null) throw new IllegalStateException("SchedulerManager 尚未初始化");
        dataSource = new HikariDataSource(hikariConfig);
    }

    /**
     * 根据具体数据库类型配置 HikariCP。
     * @param hikariConfig HikariCP 配置
     */
    protected abstract void configure(HikariConfig hikariConfig);

    /**
     * 获取连接池连接。
     * @return JDBC 连接
     * @throws SQLException 获取连接失败
     */
    @Override
    public final Connection getConnection() throws SQLException {
        ensureInitialized();
        return dataSource.getConnection();
    }

    /**
     * 同步执行已适配方言的建表语句。
     * @param createTableSql MySQL 风格建表语句
     * @throws SQLException 执行失败
     */
    @Override
    public final void executeCreateTable(String createTableSql) throws SQLException {
        try(Connection connection = getConnection(); PreparedStatement statement = connection.prepareStatement(
                SqlDialect.adaptCreateTable(createTableSql, getType()))){
            statement.execute();
        }
    }

    /**
     * 查询单行数据的异步实现。
     * @param sql 参数化 SQL
     * @param mapper 行映射器
     * @param params SQL 参数
     * @param <T> 返回类型
     * @return 异步查询结果
     */
    @Override
    public final <T> CompletableFuture<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        return supplyAsync(() -> {
            try(Connection connection = getConnection(); PreparedStatement statement = prepare(connection, sql, params);
                ResultSet resultSet = statement.executeQuery()){
                return resultSet.next() ? mapper.map(resultSet) : null;
            } catch(SQLException e){
                throw new CompletionException(e);
            }
        });
    }

    /**
     * 查询多行数据的异步实现。
     * @param sql 参数化 SQL
     * @param mapper 行映射器
     * @param params SQL 参数
     * @param <T> 返回类型
     * @return 异步查询结果列表
     */
    @Override
    public final <T> CompletableFuture<List<T>> queryList(String sql, RowMapper<T> mapper, Object... params) {
        return supplyAsync(() -> {
            List<T> result = new ArrayList<>();
            try(Connection connection = getConnection(); PreparedStatement statement = prepare(connection, sql, params);
                ResultSet resultSet = statement.executeQuery()){
                while(resultSet.next()) result.add(mapper.map(resultSet));
                return result;
            } catch(SQLException e){
                throw new CompletionException(e);
            }
        });
    }

    /**
     * 执行更新语句的异步实现。
     * @param sql 参数化 SQL
     * @param params SQL 参数
     * @return 异步影响行数
     */
    @Override
    public final CompletableFuture<Integer> executeUpdate(String sql, Object... params) {
        return supplyAsync(() -> {
            try(Connection connection = getConnection(); PreparedStatement statement = prepare(connection, sql, params)){
                return statement.executeUpdate();
            } catch(SQLException e){
                throw new CompletionException(e);
            }
        });
    }

    /**
     * 执行批量更新的异步实现。
     * @param sql 参数化 SQL
     * @param batchParams 每条语句的参数
     * @return 异步影响行数
     */
    @Override
    public final CompletableFuture<int[]> executeBatch(String sql, List<Object[]> batchParams) {
        return supplyAsync(() -> {
            try(Connection connection = getConnection(); PreparedStatement statement = connection.prepareStatement(sql)){
                for(Object[] params : batchParams){
                    bind(statement, params);
                    statement.addBatch();
                }
                return statement.executeBatch();
            } catch(SQLException e){
                throw new CompletionException(e);
            }
        });
    }

    /**
     * 在单条连接上执行事务操作。
     * @param actions 事务操作列表
     * @return 异步提交结果
     */
    @Override
    public final CompletableFuture<Boolean> executeTransaction(List<TransactionAction> actions) {
        return supplyAsync(() -> {
            try(Connection connection = getConnection()){
                boolean autoCommit = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try{
                    for(TransactionAction action : actions){
                        try(PreparedStatement statement = prepare(connection, action.sql(), action.params())){
                            statement.executeUpdate();
                        }
                    }
                    connection.commit();
                    connection.setAutoCommit(autoCommit);
                    return true;
                } catch(SQLException e){
                    connection.rollback();
                    throw e;
                } finally{
                    connection.setAutoCommit(autoCommit);
                }
            } catch(SQLException e){
                throw new CompletionException(e);
            }
        });
    }

    /**
     * 关闭 HikariCP 连接池。
     */
    @Override
    public final void close() {
        if(dataSource != null){
            dataSource.close();
            dataSource = null;
        }
        asyncExecutor = null;
    }

    private PreparedStatement prepare(Connection connection, String sql, Object[] params) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        bind(statement, params);
        return statement;
    }

    private void bind(PreparedStatement statement, Object[] params) throws SQLException {
        for(int i = 0; i < params.length; i++) statement.setObject(i + 1, params[i]);
    }

    private <T> CompletableFuture<T> supplyAsync(java.util.function.Supplier<T> supplier) {
        return CompletableFuture.supplyAsync(supplier, asyncExecutor);
    }

    private void ensureInitialized() {
        if(dataSource == null) throw new IllegalStateException("SQL 数据源尚未初始化");
    }
}
