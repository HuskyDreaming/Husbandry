package com.huskydreaming.husbandry.core.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DatabaseSettingsTest {

    @Test
    void neverShowsThePassword() {
        var settings = DatabaseSettings.DEFAULT.withType(DatabaseType.MYSQL).withPassword("hunter2");

        assertThat(settings.toString()).doesNotContain("hunter2").contains("password=***");
    }

    @Test
    void usesTheDatabasesUsualPortWhenNoneIsSet() {
        assertThat(DatabaseSettings.DEFAULT.withType(DatabaseType.POSTGRESQL).portOrDefault()).isEqualTo(5432);
        assertThat(DatabaseSettings.DEFAULT.withType(DatabaseType.MYSQL).withPort(3307).portOrDefault())
                .isEqualTo(3307);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Husbandry_", "husbandry-", "a;drop", "a b", "abcdefghijklmnopqrstuvwxyz_0123456789"})
    void rejectsATablePrefixThatIsNotSafeInEveryDatabase(String prefix) {
        assertThatIllegalArgumentException().isThrownBy(() -> DatabaseSettings.DEFAULT.withTablePrefix(prefix));
    }

    @Test
    void rejectsAPoolThatCannotWork() {
        assertThatIllegalArgumentException().isThrownBy(() -> PoolSettings.DEFAULT.withMaximumSize(0));
        assertThatIllegalArgumentException().isThrownBy(() -> PoolSettings.DEFAULT.withMinimumIdle(5));
        assertThatIllegalArgumentException().isThrownBy(
                () -> PoolSettings.DEFAULT.withMaxLifetime(Duration.ofSeconds(5)));
    }

    @Test
    void findsTypesByTheNameUsedInConfigFiles() {
        assertThat(DatabaseType.fromId(" MariaDB ")).contains(DatabaseType.MARIADB);
        assertThat(DatabaseType.fromId("oracle")).isEmpty();
        assertThat(DatabaseType.ids()).isEqualTo("sqlite, mysql, mariadb or postgresql");
    }
}
