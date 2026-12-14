package com.huskydreaming.husbandry.paper;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.paper.loader.HusbandryLoader;
import com.huskydreaming.husbandry.paper.text.Text;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Loads the real plugin, so plugin.yml, config.yml, the wiring and the database are all checked together. */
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
        assertThat(plugin.getDataFolder().toPath().resolve(DatabaseSettings.DEFAULT.file())).exists();

        server.getPluginManager().disablePlugin(plugin);

        assertThat(plugin.isEnabled()).isFalse();
    }

    @Test
    void writesTheDefaultConfigForServerOwnersToEdit() {
        var plugin = MockBukkit.load(HusbandryPlugin.class);

        assertThat(plugin.getDataFolder().toPath().resolve("config.yml")).isRegularFile();
    }

    @Test
    void writesItsEnglishForServerOwnersToTranslate() {
        var plugin = MockBukkit.load(HusbandryPlugin.class);

        assertThat(plugin.getDataFolder().toPath().resolve("lang/en_us.yml")).isRegularFile();
    }

    @Test
    void speaksEachPlayersLanguageFromItsFileOnlyWhileItRuns() throws IOException {
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        var pluginManager = server.getPluginManager();
        pluginManager.disablePlugin(plugin);
        Files.writeString(plugin.getDataFolder().toPath().resolve("lang/de_de.yml"), """
                milking:
                  dry: "Diesmal keine Milch."
                """);
        pluginManager.enablePlugin(plugin);
        var dry = Text.of("milking.dry");

        assertThat(TestText.in(Locale.GERMANY, dry)).isEqualTo("Diesmal keine Milch.");
        assertThat(TestText.english(dry)).isEqualTo("No milk this time.");

        pluginManager.disablePlugin(plugin);

        assertThat(GlobalTranslator.translator().translate((TranslatableComponent) dry, Locale.US)).isNull();
    }

    @Test
    void aMistakeInTheConfigStopsThePluginInsteadOfCrashingIt() throws IOException {
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        var pluginManager = server.getPluginManager();
        pluginManager.disablePlugin(plugin);
        var config = plugin.getDataFolder().toPath().resolve("config.yml");
        Files.writeString(config, Files.readString(config).replace("type: sqlite", "type: oracle"));
        plugin.reloadConfig();

        pluginManager.enablePlugin(plugin);

        assertThat(plugin.isEnabled()).isFalse();
    }

    @Test
    void pluginYmlNamesTheLoaderThatDownloadsTheDatabaseDriver() throws IOException {
        try (var stream = getClass().getResourceAsStream("/plugin.yml")) {
            assertThat(stream).isNotNull();
            var pluginYml = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

            assertThat(pluginYml.getString("paper-plugin-loader")).isEqualTo(HusbandryLoader.class.getName());
            assertThat(pluginYml.contains("libraries")).as("Paper would download these on top of the loader's").isFalse();
        }
    }
}
