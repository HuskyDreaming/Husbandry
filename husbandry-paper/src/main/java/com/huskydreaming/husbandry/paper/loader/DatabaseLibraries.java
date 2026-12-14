package com.huskydreaming.husbandry.paper.loader;

import com.huskydreaming.husbandry.bukkit.config.DatabaseConfig;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.database.DatabaseType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Predicate;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/**
 * The libraries Husbandry needs when the server starts: HikariCP, and the driver for the configured database. Their
 * Maven coordinates come from {@value #RESOURCE}, which the build writes from the version catalog.
 */
public final class DatabaseLibraries {

    static final String RESOURCE = "/husbandry/libraries.properties";
    private static final String HIKARICP = "hikaricp";

    /** A class only HikariCP has, to tell whether the server already has it. */
    static final String HIKARICP_CLASS = "com.zaxxer.hikari.HikariDataSource";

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

    /**
     * What to download, as {@code group:artifact:version}: HikariCP and the type's driver, leaving out any the server
     * already has. Paper ships MySQL and SQLite drivers of its own, and the server's classes come before a plugin's,
     * so a downloaded copy of those would never be used.
     *
     * @param serverHas whether the server can already load a class, by its name
     */
    public List<String> toDownload(DatabaseType type, Predicate<String> serverHas) {
        var libraries = new ArrayList<String>(2);
        if (!serverHas.test(HIKARICP_CLASS)) {
            libraries.add(coordinates(HIKARICP));
        }
        if (!serverHas.test(type.driverClass())) {
            libraries.add(coordinates(type.id()));
        }
        return List.copyOf(libraries);
    }

    /**
     * The database chosen in this config.yml. SQLite when there is no config yet, the file can't be read, or it names
     * a type Husbandry doesn't know: the plugin then reports the mistake as it starts.
     *
     * <p>Reads {@code database.type} with SnakeYAML. Paper runs the loader before the server exists, and Bukkit's own
     * config classes log their errors through the server.
     */
    public static DatabaseType configuredType(Path configFile) {
        var fallback = DatabaseSettings.DEFAULT.type();
        if (!Files.isRegularFile(configFile)) {
            return fallback;
        }
        try (var reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            Object config = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
            if (config instanceof Map<?, ?> root
                    && root.get(DatabaseConfig.SECTION) instanceof Map<?, ?> database
                    && database.get(DatabaseConfig.TYPE) instanceof String type) {
                return DatabaseType.fromId(type).orElse(fallback);
            }
            return fallback;
        } catch (IOException | YAMLException exception) {
            return fallback;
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
