package com.huskydreaming.husbandry.core.repository.sql;

import java.sql.Connection;
import java.sql.SQLException;

/** Work done with the database connection that produces no result. */
@FunctionalInterface
public interface SqlAction {

    void run(Connection connection) throws SQLException;
}
