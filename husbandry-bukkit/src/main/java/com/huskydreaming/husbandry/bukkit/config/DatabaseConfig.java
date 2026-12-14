package com.huskydreaming.husbandry.bukkit.config;

import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.database.DatabaseType;
import com.huskydreaming.husbandry.core.database.PoolSettings;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import org.bukkit.configuration.ConfigurationSection;
import org.jspecify.annotations.Nullable;

/** Reads the {@code database} section of config.yml. Anything left out keeps its default. */
@UtilityClass
public class DatabaseConfig {

    /** The section's name in config.yml. */
    public static final String SECTION = "database";

    /** The keys of its settings, and of the {@code pool} section's. */
    public static final String TYPE = "type";
    private static final String FILE = "file";
    private static final String HOST = "host";
    private static final String PORT = "port";
    private static final String NAME = "name";
    private static final String USERNAME = "username";
    private static final String PASSWORD = "password";
    private static final String TABLE_PREFIX = "table-prefix";
    private static final String POOL = "pool";
    private static final String PROPERTIES = "properties";
    private static final String MAXIMUM_SIZE = "maximum-size";
    private static final String MINIMUM_IDLE = "minimum-idle";
    private static final String CONNECTION_TIMEOUT_SECONDS = "connection-timeout-seconds";
    private static final String MAX_LIFETIME_MINUTES = "max-lifetime-minutes";

    /**
     * @param section the {@code database} section, or null if config.yml has none
     * @throws IllegalArgumentException if a setting can't work, such as an unknown type or a port out of range
     */
    public static DatabaseSettings read(@Nullable ConfigurationSection section) {
        var defaults = DatabaseSettings.DEFAULT;
        if (section == null) {
            return defaults;
        }
        var typeId = section.getString(TYPE, defaults.type().id());
        var type = DatabaseType.fromId(typeId).orElseThrow(() -> new IllegalArgumentException(
                TYPE + " must be " + DatabaseType.ids() + ", not '" + typeId + "'"));
        return new DatabaseSettings(
                type,
                section.getString(FILE, defaults.file()),
                section.getString(HOST, defaults.host()),
                section.getInt(PORT, defaults.port()),
                section.getString(NAME, defaults.database()),
                section.getString(USERNAME, defaults.username()),
                section.getString(PASSWORD, defaults.password()),
                section.getString(TABLE_PREFIX, defaults.tablePrefix()),
                pool(section.getConfigurationSection(POOL)),
                properties(section.getConfigurationSection(PROPERTIES)));
    }

    private static PoolSettings pool(@Nullable ConfigurationSection section) {
        var defaults = PoolSettings.DEFAULT;
        if (section == null) {
            return defaults;
        }
        return new PoolSettings(
                section.getInt(MAXIMUM_SIZE, defaults.maximumSize()),
                section.getInt(MINIMUM_IDLE, defaults.minimumIdle()),
                Duration.ofSeconds(section.getLong(CONNECTION_TIMEOUT_SECONDS,
                        defaults.connectionTimeout().toSeconds())),
                Duration.ofMinutes(section.getLong(MAX_LIFETIME_MINUTES, defaults.maxLifetime().toMinutes())));
    }

    private static Map<String, String> properties(@Nullable ConfigurationSection section) {
        var properties = new LinkedHashMap<String, String>();
        if (section != null) {
            section.getValues(false).forEach((key, value) -> properties.put(key, String.valueOf(value)));
        }
        return properties;
    }
}
