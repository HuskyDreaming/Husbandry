package com.huskydreaming.husbandry.paper.loader;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.core.database.DatabaseType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DatabaseLibrariesTest {

    private static final Predicate<String> EMPTY_SERVER = _ -> false;

    private final DatabaseLibraries libraries = DatabaseLibraries.load();

    @TempDir
    Path folder;

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void downloadsHikariAndOnlyTheDriverForTheDatabase(DatabaseType type) {
        var coordinates = libraries.toDownload(type, EMPTY_SERVER);

        assertThat(coordinates).hasSize(2);
        assertThat(coordinates.getFirst()).startsWith("com.zaxxer:HikariCP:");
        // Written by the build: a real version, not a placeholder left in.
        assertThat(coordinates).allSatisfy(library -> assertThat(library).matches("[\\w.-]+:[\\w.-]+:\\d[\\w.-]*"));
    }

    @Test
    void skipsADriverTheServerAlreadyHas() {
        Predicate<String> paper = DatabaseType.MYSQL.driverClass()::equals;

        assertThat(libraries.toDownload(DatabaseType.MYSQL, paper)).singleElement()
                .asString().startsWith("com.zaxxer:HikariCP:");
        assertThat(libraries.toDownload(DatabaseType.MARIADB, paper)).hasSize(2);
    }

    @Test
    void downloadsNothingWhenTheServerHasEverything() {
        assertThat(libraries.toDownload(DatabaseType.POSTGRESQL, _ -> true)).isEmpty();
    }

    @Test
    void readsTheTypeFromConfigYml() throws IOException {
        var config = write("""
                database:
                  type: postgresql
                  host: localhost
                """);

        assertThat(DatabaseLibraries.configuredType(config)).isEqualTo(DatabaseType.POSTGRESQL);
    }

    @Test
    void usesSqliteOnTheFirstStartBeforeThereIsAConfig() {
        assertThat(DatabaseLibraries.configuredType(folder.resolve("config.yml"))).isEqualTo(DatabaseType.SQLITE);
    }

    @Test
    void usesSqliteWhenTheConfigIsBrokenSoThePluginCanReportIt() throws IOException {
        assertThat(DatabaseLibraries.configuredType(write("database: [unclosed"))).isEqualTo(DatabaseType.SQLITE);
        assertThat(DatabaseLibraries.configuredType(write("database:\n  type: oracle\n")))
                .isEqualTo(DatabaseType.SQLITE);
    }

    @Test
    void theLoaderDownloadsWhatTheServerIsMissing() throws IOException {
        // The tests have HikariCP but no MySQL driver, like a server without one.
        write("database:\n  type: mysql\n");
        var classpath = new RecordingClasspath(folder);

        new HusbandryLoader().classloader(classpath);

        assertThat(classpath.libraries()).hasSize(1);
    }

    @Test
    void theLoaderAddsNothingWhenTheServerHasEverything() throws IOException {
        // The tests have HikariCP and the SQLite driver, as Paper has its SQLite driver.
        write("database:\n  type: sqlite\n");
        var classpath = new RecordingClasspath(folder);

        new HusbandryLoader().classloader(classpath);

        assertThat(classpath.libraries()).isEmpty();
    }

    private Path write(String yaml) throws IOException {
        return Files.writeString(folder.resolve(HusbandryLoader.CONFIG_FILE), yaml);
    }
}
