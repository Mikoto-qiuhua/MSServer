package org.qiuhua.server.module.database.sql;

/**
 * 事务中的一条参数化 SQL 操作。
 * @param sql SQL 模板
 * @param params SQL 参数
 */
public record TransactionAction(String sql, Object[] params) {
}
