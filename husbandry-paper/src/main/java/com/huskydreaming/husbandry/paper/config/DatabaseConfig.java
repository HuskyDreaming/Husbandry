package com.huskydreaming.husbandry.paper.config;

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

    /**
     * @param section the {@code database} section, or null if config.yml has none
     * @throws IllegalArgumentException if a setting can't work, such as an unknown type or a port out of range
     */
    public static DatabaseSettings read(@Nullable ConfigurationSection section) {
        var defaults = DatabaseSettings.DEFAULT;
        if (section == null) {
            return defaults;
        }
        var typeId = section.getString("type", defaults.type().id());
        var type = DatabaseType.fromId(typeId).orElseThrow(() -> new IllegalArgumentException(
                "type must be " + DatabaseType.ids() + ", not '" + typeId + "'"));
        return new DatabaseSettings(
                type,
                section.getString("file", defaults.file()),
                section.getString("host", defaults.host()),
                section.getInt("port", defaults.port()),
                section.getString("name", defaults.database()),
                section.getString("username", defaults.username()),
                section.getString("password", defaults.password()),
                section.getString("table-prefix", defaults.tablePrefix()),
                pool(section.getConfigurationSection("pool")),
                properties(section.getConfigurationSection("properties")));
    }

    private static PoolSettings pool(@Nullable ConfigurationSection section) {
        var defaults = PoolSettings.DEFAULT;
        if (section == null) {
            return defaults;
        }
        return new PoolSettings(
                section.getInt("maximum-size", defaults.maximumSize()),
                section.getInt("minimum-idle", defaults.minimumIdle()),
                Duration.ofSeconds(section.getLong("connection-timeout-seconds",
                        defaults.connectionTimeout().toSeconds())),
                Duration.ofMinutes(section.getLong("max-lifetime-minutes", defaults.maxLifetime().toMinutes())));
    }

    private static Map<String, String> properties(@Nullable ConfigurationSection section) {
        var properties = new LinkedHashMap<String, String>();
        if (section != null) {
            section.getValues(false).forEach((key, value) -> properties.put(key, String.valueOf(value)));
        }
        return properties;
    }
}
