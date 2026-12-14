package com.huskydreaming.husbandry.bukkit.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.core.database.DatabaseType;
import com.huskydreaming.husbandry.core.database.PoolSettings;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class DatabaseConfigTest {

    @Test
    void theShippedConfigMeansTheDefaults() throws Exception {
        try (var stream = getClass().getResourceAsStream("/config.yml")) {
            assertThat(stream).isNotNull();
            var config = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

            assertThat(DatabaseConfig.read(config.getConfigurationSection(DatabaseConfig.SECTION)))
                    .isEqualTo(DatabaseSettings.DEFAULT);
        }
    }

    @Test
    void readsAServerDatabase() throws InvalidConfigurationException {
        var section = section("""
                database:
                  type: MariaDB
                  host: db.example.net
                  port: 3307
                  name: farm
                  username: farmer
                  password: 12345
                  table-prefix: survival_
                  pool:
                    maximum-size: 8
                    connection-timeout-seconds: 5
                  properties:
                    sslMode: REQUIRED
                """);

        var settings = DatabaseConfig.read(section);

        assertThat(settings.type()).isEqualTo(DatabaseType.MARIADB);
        assertThat(settings.host()).isEqualTo("db.example.net");
        assertThat(settings.port()).isEqualTo(3307);
        assertThat(settings.database()).isEqualTo("farm");
        assertThat(settings.username()).isEqualTo("farmer");
        assertThat(settings.password()).isEqualTo("12345");
        assertThat(settings.tablePrefix()).isEqualTo("survival_");
        assertThat(settings.pool()).isEqualTo(PoolSettings.DEFAULT
                .withMaximumSize(8)
                .withConnectionTimeout(Duration.ofSeconds(5)));
        assertThat(settings.properties()).isEqualTo(Map.of("sslMode", "REQUIRED"));
    }

    @Test
    void usesTheDefaultsWhenThereIsNoDatabaseSection() {
        assertThat(DatabaseConfig.read(null)).isEqualTo(DatabaseSettings.DEFAULT);
    }

    @Test
    void namesTheTypesItKnowsWhenTheTypeIsWrong() throws InvalidConfigurationException {
        var section = section("""
                database:
                  type: oracle
                """);

        assertThatIllegalArgumentException().isThrownBy(() -> DatabaseConfig.read(section))
                .withMessage("type must be sqlite, mysql, mariadb or postgresql, not 'oracle'");
    }

    private static org.bukkit.configuration.ConfigurationSection section(String yaml)
            throws InvalidConfigurationException {
        var config = new YamlConfiguration();
        config.loadFromString(yaml);
        return config.getConfigurationSection(DatabaseConfig.SECTION);
    }
}
