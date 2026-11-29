package org.qiuhua.server.module.database.sql;

import org.qiuhua.server.module.database.config.DatabaseType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 将通用的 MySQL 建表语句和 UPSERT 语句转换为目标数据库方言。
 */
public final class SqlDialect {
    private SqlDialect() {
    }

    /**
     * 按数据库类型转换建表 SQL。
     * @param mysqlSql MySQL 风格 SQL
     * @param type 目标数据库类型
     * @return 目标方言 SQL
     */
    public static String adaptCreateTable(String mysqlSql, DatabaseType type) {
        if(type != DatabaseType.SQLITE) return mysqlSql;
        return mysqlSql
                .replaceAll("(?i)BIGINT\\s+PRIMARY KEY\\s+AUTO_INCREMENT", "INTEGER PRIMARY KEY AUTOINCREMENT")
                .replaceAll("(?i)INT\\s+PRIMARY KEY\\s+AUTO_INCREMENT", "INTEGER PRIMARY KEY AUTOINCREMENT")
                .replaceAll("(?i)BIGINT", "INTEGER")
                .replaceAll("(?i)VARCHAR\\(\\d+\\)", "TEXT")
                .replaceAll("(?i)\\bLONGTEXT\\b", "TEXT")
                .replaceAll("(?i)DECIMAL\\(\\d+,\\d+\\)", "REAL")
                .replaceAll("(?i)TINYINT\\(1\\)", "INTEGER")
                .replaceAll("(?i)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4", "")
                .replaceAll("(?i)COMMENT\\s+'[^']*'", "");
    }

    /**
     * 构建包含占位符的 UPSERT SQL。
     * @param table 表名
     * @param columns 插入列
     * @param conflictColumns SQLite 冲突列
     * @param updateColumns MySQL 更新列
     * @param type 数据库类型
     * @return 参数化 SQL
     */
    public static String buildUpsert(String table, List<String> columns, List<String> conflictColumns,
                                     List<String> updateColumns, DatabaseType type) {
        String columnSql = String.join(", ", columns);
        String placeholders = columns.stream().map(value -> "?").collect(Collectors.joining(", "));
        if(type == DatabaseType.MYSQL){
            String updates = updateColumns.stream()
                    .map(column -> column + " = VALUES(" + column + ")")
                    .collect(Collectors.joining(", "));
            return "INSERT INTO " + table + " (" + columnSql + ") VALUES (" + placeholders + ") ON DUPLICATE KEY UPDATE " + updates;
        }
        String conflicts = String.join(", ", conflictColumns);
        String updates = updateColumns.stream()
                .map(column -> column + " = excluded." + column)
                .collect(Collectors.joining(", "));
        return "INSERT INTO " + table + " (" + columnSql + ") VALUES (" + placeholders + ") ON CONFLICT (" + conflicts + ") DO UPDATE SET " + updates;
    }
}
