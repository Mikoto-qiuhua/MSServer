package org.qiuhua.server.module.database.sql;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 将 JDBC 查询结果中的当前行映射为业务对象。
 * @param <T> 映射后的对象类型
 */
@FunctionalInterface
public interface RowMapper<T> {
    /**
     * 映射结果集当前行。
     * @param resultSet 当前结果集
     * @return 映射对象
     * @throws SQLException JDBC 读取失败
     */
    T map(ResultSet resultSet) throws SQLException;
}
