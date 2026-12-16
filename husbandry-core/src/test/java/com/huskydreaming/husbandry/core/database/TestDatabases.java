package com.huskydreaming.husbandry.core.database;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Assumptions;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Databases for tests. SQLite is a file in the test's folder. MySQL, MariaDB and PostgreSQL are real servers in
 * Docker, each started the first time a test needs it and shared by the tests after it. A test that needs one is
 * skipped when Docker isn't running, or fails where Docker is required, as in CI.
 */
public final class TestDatabases {

    /** True where Docker must be running, as the build sets it in CI, so no database test is quietly skipped there. */
    public static final String REQUIRE_DOCKER = "husbandry.requireDocker";

    private static final Map<DatabaseType, JdbcDatabaseContainer<?>> SERVERS = new ConcurrentHashMap<>();

    private TestDatabases() {
    }

    /**
     * Settings for an empty set of tables. On a shared server each call gets its own table prefix, so tests never see
     * each other's rows. Connect with {@code folder} as the data folder.
     */
    public static DatabaseSettings settings(DatabaseType type, Path folder) {
        if (type == DatabaseType.SQLITE) {
            return DatabaseSettings.DEFAULT;
        }
        var reason = "Docker isn't running, so there is no " + type.displayName() + " server to test with";
        boolean docker = DockerClientFactory.instance().isDockerAvailable();
        if (Boolean.getBoolean(REQUIRE_DOCKER) && !docker) {
            throw new IllegalStateException(reason + ", and " + REQUIRE_DOCKER + " says it must be");
        }
        Assumptions.assumeTrue(docker, reason);
        var server = SERVERS.computeIfAbsent(type, TestDatabases::start);
        return DatabaseSettings.DEFAULT
                .withType(type)
                .withHost(server.getHost())
                .withPort(server.getMappedPort(type.defaultPort()))
                .withDatabase(server.getDatabaseName())
                .withUsername(server.getUsername())
                .withPassword(server.getPassword())
                .withTablePrefix("t" + UUID.randomUUID().toString().substring(0, 8) + "_");
    }

    public static Database connect(DatabaseType type, Path folder) {
        return Database.connect(settings(type, folder), folder);
    }

    private static JdbcDatabaseContainer<?> start(DatabaseType type) {
        JdbcDatabaseContainer<?> server = switch (type) {
            case MYSQL -> new MySQLContainer("mysql:8.4");
            case MARIADB -> new MariaDBContainer("mariadb:11.4");
            case POSTGRESQL -> new PostgreSQLContainer("postgres:17-alpine");
            case SQLITE -> throw new IllegalArgumentException("SQLite needs no server");
        };
        server.start();
        return server;
    }
}
