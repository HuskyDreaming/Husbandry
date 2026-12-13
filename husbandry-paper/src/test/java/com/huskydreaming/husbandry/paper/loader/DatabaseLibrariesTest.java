package com.huskydreaming.husbandry.paper.loader;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.core.database.DatabaseType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DatabaseLibrariesTest {

    private final DatabaseLibraries libraries = DatabaseLibraries.load();

    @TempDir
    Path folder;

    @ParameterizedTest
    @EnumSource(DatabaseType.class)
    void downloadsHikariAndOnlyTheDriverForTheDatabase(DatabaseType type) {
        var coordinates = libraries.forType(type);

        assertThat(coordinates).hasSize(2);
        assertThat(coordinates.getFirst()).startsWith("com.zaxxer:HikariCP:");
        // Written by the build: a real version, not a placeholder left in.
        assertThat(coordinates).allSatisfy(library -> assertThat(library).matches("[\\w.-]+:[\\w.-]+:\\d[\\w.-]*"));
    }

    @Test
    void picksTheDriverNamedInConfigYml() throws IOException {
        var config = write("""
                database:
                  type: postgresql
                  host: localhost
                """);

        assertThat(libraries.forConfig(config)).isEqualTo(libraries.forType(DatabaseType.POSTGRESQL));
    }

    @Test
    void usesSqliteOnTheFirstStartBeforeThereIsAConfig() {
        assertThat(libraries.forConfig(folder.resolve("config.yml"))).isEqualTo(libraries.forType(DatabaseType.SQLITE));
    }

    @Test
    void usesSqliteWhenTheConfigIsBrokenSoThePluginCanReportIt() throws IOException {
        assertThat(libraries.forConfig(write("database: [unclosed"))).isEqualTo(libraries.forType(DatabaseType.SQLITE));
        assertThat(libraries.forConfig(write("database:\n  type: oracle\n")))
                .isEqualTo(libraries.forType(DatabaseType.SQLITE));
    }

    @Test
    void theLoaderAddsTheLibrariesToThePluginsClasspath() throws IOException {
        write("database:\n  type: mysql\n");
        var classpath = new RecordingClasspath(folder);

        new HusbandryLoader().classloader(classpath);

        assertThat(classpath.libraries()).hasSize(1);
    }

    private Path write(String yaml) throws IOException {
        return Files.writeString(folder.resolve(HusbandryLoader.CONFIG_FILE), yaml);
    }
}
