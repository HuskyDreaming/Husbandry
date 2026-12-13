package com.huskydreaming.husbandry.core.repository.sql;

import java.sql.Connection;
import java.sql.SQLException;

/** Work done with the database connection that produces a result. */
@FunctionalInterface
public interface SqlWork<T> {

    T run(Connection connection) throws SQLException;
}
