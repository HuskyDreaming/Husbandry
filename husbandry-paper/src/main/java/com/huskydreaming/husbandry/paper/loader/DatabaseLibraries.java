package com.huskydreaming.husbandry.paper.loader;

import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.database.DatabaseType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/**
 * The libraries Husbandry downloads when the server starts: HikariCP, and the driver for the configured database.
 * Their Maven coordinates come from {@value #RESOURCE}, which the build writes from the version catalog.
 */
public final class DatabaseLibraries {

    static final String RESOURCE = "/husbandry/libraries.properties";
    private static final String HIKARICP = "hikaricp";

    private final Properties coordinates;

    private DatabaseLibraries(Properties coordinates) {
        this.coordinates = coordinates;
    }

    /** Reads the coordinates from the plugin jar. */
    public static DatabaseLibraries load() {
        try (var stream = DatabaseLibraries.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                throw new IllegalStateException("Husbandry's jar is missing " + RESOURCE);
            }
            var coordinates = new Properties();
            coordinates.load(stream);
            return new DatabaseLibraries(coordinates);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** HikariCP, then the type's driver, as {@code group:artifact:version}. */
    public List<String> forType(DatabaseType type) {
        return List.of(coordinates(HIKARICP), coordinates(type.id()));
    }

    /**
     * The libraries for the database chosen in this config.yml. SQLite's when there is no config yet, the file can't be
     * read, or it names a type Husbandry doesn't know: the plugin then reports the mistake as it starts.
     */
    public List<String> forConfig(Path configFile) {
        return forType(configuredType(configFile).orElse(DatabaseSettings.DEFAULT.type()));
    }

    /**
     * Reads {@code database.type} with SnakeYAML. Paper runs the loader before the server exists, and Bukkit's own
     * config classes log their errors through the server.
     */
    static Optional<DatabaseType> configuredType(Path configFile) {
        if (!Files.isRegularFile(configFile)) {
            return Optional.empty();
        }
        try (var reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            Object config = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
            if (config instanceof Map<?, ?> root
                    && root.get("database") instanceof Map<?, ?> database
                    && database.get("type") instanceof String type) {
                return DatabaseType.fromId(type);
            }
            return Optional.empty();
        } catch (IOException | YAMLException exception) {
            return Optional.empty();
        }
    }

    private String coordinates(String key) {
        var value = coordinates.getProperty(key);
        if (value == null) {
            throw new IllegalStateException(RESOURCE + " has no '" + key + "'");
        }
        return value;
    }
}
