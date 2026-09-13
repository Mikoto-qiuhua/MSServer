package org.qiuhua.server.module.database.sql;

import com.zaxxer.hikari.HikariConfig;
import org.qiuhua.server.module.database.config.DatabaseType;
import org.qiuhua.server.utils.FileUtils;

/**
 * SQLite HikariCP 数据源。
 */
public class SqliteDataSource extends AbstractHikariDataSource {
    /**
     * 创建未初始化的数据源。
     */
    public SqliteDataSource() {
    }

    /**
     * 配置 SQLite JDBC 连接池。
     * @param hikariConfig HikariCP 配置
     */
    @Override
    protected void configure(HikariConfig hikariConfig) {
        hikariConfig.setJdbcUrl("jdbc:sqlite:" + FileUtils.getDataFolder().toPath()
                .resolve("ServerData.db").toAbsolutePath());
        hikariConfig.setMaximumPoolSize(1);
        hikariConfig.setMinimumIdle(1);
        hikariConfig.setConnectionTestQuery("SELECT 1");
    }

    /**
     * 获取数据库类型。
     * @return SQLite
     */
    @Override
    public DatabaseType getType() {
        return DatabaseType.SQLITE;
    }
}
