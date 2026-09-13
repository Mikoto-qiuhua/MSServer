package org.qiuhua.server.module.database.sql;

import com.zaxxer.hikari.HikariConfig;
import org.qiuhua.server.module.database.config.DatabaseConfig;
import org.qiuhua.server.module.database.config.DatabaseType;

/**
 * MySQL HikariCP 数据源。
 */
public class MySqlDataSource extends AbstractHikariDataSource {
    /**
     * 创建未初始化的数据源。
     */
    public MySqlDataSource() {
    }

    /**
     * 配置 MySQL JDBC 连接池。
     * @param hikariConfig HikariCP 配置
     */
    @Override
    protected void configure(HikariConfig hikariConfig) {
        hikariConfig.setDriverClassName("com.mysql.cj.jdbc.Driver");
        hikariConfig.setJdbcUrl("jdbc:mysql://" + DatabaseConfig.mysqlHost + ":" + DatabaseConfig.mysqlPort + "/" + DatabaseConfig.mysqlDatabase + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC");
        hikariConfig.setUsername(DatabaseConfig.mysqlUsername);
        hikariConfig.setPassword(DatabaseConfig.mysqlPassword);
        hikariConfig.setMinimumIdle(DatabaseConfig.mysqlMinIdle);
        hikariConfig.setMaximumPoolSize(DatabaseConfig.mysqlMaxPool);
        hikariConfig.setConnectionTimeout(DatabaseConfig.mysqlConnectionTimeout);
        hikariConfig.setIdleTimeout(DatabaseConfig.mysqlIdleTimeout);
        hikariConfig.setMaxLifetime(DatabaseConfig.mysqlMaxLifetime);
        hikariConfig.setPoolName("MSServer-MySQL");
    }

    /**
     * 获取数据库类型。
     * @return MySQL
     */
    @Override
    public DatabaseType getType() {
        return DatabaseType.MYSQL;
    }
}
