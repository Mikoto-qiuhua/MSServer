package org.qiuhua.server.module.database.sql;

import org.qiuhua.server.module.database.config.DatabaseType;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * SQL 数据源接口，统一提供异步查询、更新、批处理和事务能力。
 */
public interface SqlDataSource extends AutoCloseable {
    /**
     * 使用数据库配置初始化连接池。
     */
    void init();

    /**
     * 获取一条原始 JDBC 连接，调用方负责关闭。
     * @return JDBC 连接
     * @throws SQLException 获取连接失败
     */
    Connection getConnection() throws SQLException;

    /**
     * 同步执行建表语句，仅用于初始化阶段。
     * @param createTableSql MySQL 风格建表语句
     * @throws SQLException 执行失败
     */
    void executeCreateTable(String createTableSql) throws SQLException;

    /**
     * 异步查询单行数据。
     * @param sql 参数化 SQL
     * @param mapper 行映射器
     * @param params SQL 参数
     * @param <T> 返回类型
     * @return 查询结果，未命中时为 null
     */
    <T> CompletableFuture<T> queryOne(String sql, RowMapper<T> mapper, Object... params);

    /**
     * 异步查询多行数据。
     * @param sql 参数化 SQL
     * @param mapper 行映射器
     * @param params SQL 参数
     * @param <T> 返回类型
     * @return 查询结果列表
     */
    <T> CompletableFuture<List<T>> queryList(String sql, RowMapper<T> mapper, Object... params);

    /**
     * 异步执行更新语句。
     * @param sql 参数化 SQL
     * @param params SQL 参数
     * @return 影响行数
     */
    CompletableFuture<Integer> executeUpdate(String sql, Object... params);

    /**
     * 异步执行批量更新。
     * @param sql 参数化 SQL
     * @param batchParams 每条语句的参数
     * @return 每条语句的影响行数
     */
    CompletableFuture<int[]> executeBatch(String sql, List<Object[]> batchParams);

    /**
     * 异步执行事务中的多条 SQL。
     * @param actions 事务操作列表
     * @return 事务是否提交成功
     */
    CompletableFuture<Boolean> executeTransaction(List<TransactionAction> actions);

    /**
     * 获取数据源类型。
     * @return 数据库类型
     */
    DatabaseType getType();
}
