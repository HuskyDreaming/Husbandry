package com.huskydreaming.husbandry.paper;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.core.inject.CoreModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Loads the real plugin, so plugin.yml, the Guice wiring and the database are all checked together. */
class HusbandryPluginTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void startsAndStopsCleanly() {
        var plugin = MockBukkit.load(HusbandryPlugin.class);

        assertThat(plugin.isEnabled()).isTrue();
        assertThat(plugin.getDataFolder().toPath().resolve(CoreModule.DATABASE_FILE)).exists();

        server.getPluginManager().disablePlugin(plugin);

        assertThat(plugin.isEnabled()).isFalse();
    }
}
