package com.huskydreaming.husbandry.plugin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.bukkit.config.BalanceConfig;
import com.huskydreaming.husbandry.bukkit.ledger.LedgerItem;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.paper.PaperSupport;
import com.huskydreaming.husbandry.paper.loader.HusbandryLoader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Sheep;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/**
 * Loads the real plugin, as Paper does, so paper-plugin.yml, config.yml, the wiring and the database are all checked
 * together.
 */
class HusbandryPluginTest {

    private static final String PLUGIN_YML = "plugin.yml";
    private static final String PAPER_PLUGIN_YML = "paper-plugin.yml";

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
    void writesTheDefaultBalanceForServerOwnersToEdit() {
        var plugin = MockBukkit.load(HusbandryPlugin.class);

        assertThat(plugin.getDataFolder().toPath().resolve(BalanceConfig.FILE)).isRegularFile();
    }

    @Test
    void playsByItsBalance() throws IOException {
        var world = server.addSimpleWorld("world");
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        var pluginManager = server.getPluginManager();
        pluginManager.disablePlugin(plugin);
        Files.writeString(plugin.getDataFolder().toPath().resolve(BalanceConfig.FILE), """
                animals:
                  sizes: [0.5, 0.6, 0.7, 0.8, 0.9]
                """);
        pluginManager.enablePlugin(plugin);
        var sheep = world.spawn(new Location(world, 0, 64, 0), Sheep.class);
        TestAnimals.canScale(sheep);
        TestAnimals.track(new BukkitHolders(new PdcTrees(plugin)), sheep, 5);
        var player = server.addPlayer();
        player.getInventory().setItemInMainHand(
                new LedgerItem(plugin, PaperSupport.create(plugin).itemText(Locale.ROOT)).create());

        pluginManager.callEvent(new PlayerInteractEntityEvent(player, sheep, EquipmentSlot.HAND));

        assertThat(TestAnimals.sizeModifier(plugin, sheep).getAmount()).as("a 5 star sheep at 90%% of its size")
                .isCloseTo(-0.1, within(1e-9));
    }

    @Test
    void addsWhatsNewToTheServersFilesAndKeepsTheirOwn() throws IOException {
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        var pluginManager = server.getPluginManager();
        pluginManager.disablePlugin(plugin);
        var balance = plugin.getDataFolder().toPath().resolve(BalanceConfig.FILE);
        var english = plugin.getDataFolder().toPath().resolve("lang/en_us.yml");
        var ownBalance = """
                # Our server breeds fast.
                breeding:
                  mutation-chance: 0.2
                """;
        var ownEnglish = """
                ledger:
                  item:
                    name: "Farm Book"
                """;
        Files.writeString(balance, ownBalance);
        Files.writeString(english, ownEnglish);

        pluginManager.enablePlugin(plugin);

        assertThat(plugin.isEnabled()).isTrue();
        assertThat(Files.readString(balance)).startsWith(ownBalance).contains("\nmood:\n", "  hurt: 15\n");
        assertThat(Files.readString(english)).startsWith(ownEnglish.stripTrailing()).contains("    mood: \"Mood <mood>\"");
    }

    @Test
    void aMistakeInTheBalanceStopsThePluginInsteadOfPlayingByIt() throws IOException {
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        var pluginManager = server.getPluginManager();
        pluginManager.disablePlugin(plugin);
        Files.writeString(plugin.getDataFolder().toPath().resolve(BalanceConfig.FILE), """
                breeding:
                  mutation-chance: 2
                """);

        pluginManager.enablePlugin(plugin);

        assertThat(plugin.isEnabled()).isFalse();
    }

    @Test
    void aBalanceThatIsntYamlStopsThePlugin() throws IOException {
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        var pluginManager = server.getPluginManager();
        pluginManager.disablePlugin(plugin);
        Files.writeString(plugin.getDataFolder().toPath().resolve(BalanceConfig.FILE), "breeding: [0.05\n");

        pluginManager.enablePlugin(plugin);

        assertThat(plugin.isEnabled()).isFalse();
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
    void paperPluginYmlNamesTheLoaderThatDownloadsTheDatabaseDriver() throws IOException {
        var paperPluginYml = descriptor(PAPER_PLUGIN_YML);

        assertThat(paperPluginYml.getString("loader")).isEqualTo(HusbandryLoader.class.getName());
        assertThat(paperPluginYml.getBoolean("folia-supported")).isTrue();
        assertThat(paperPluginYml.contains("libraries")).as("only Spigot downloads libraries itself").isFalse();
    }

    @Test
    void pluginYmlHasSpigotDownloadTheLibrariesItLacks() throws IOException {
        var pluginYml = descriptor(PLUGIN_YML);

        assertThat(pluginYml.getStringList("libraries")).anyMatch(library -> library.startsWith("com.zaxxer:HikariCP:"))
                .anyMatch(library -> library.startsWith("org.mariadb.jdbc:mariadb-java-client:"))
                .anyMatch(library -> library.startsWith("org.postgresql:postgresql:"))
                .anyMatch(library -> library.startsWith("net.kyori:adventure-api:"))
                .anyMatch(library -> library.startsWith("net.kyori:adventure-text-minimessage:"))
                .noneMatch(library -> library.contains("${"));
        assertThat(pluginYml.contains("paper-plugin-loader")).as("Paper reads paper-plugin.yml instead").isFalse();
    }

    @Test
    void bothDescriptorsDescribeTheSamePlugin() throws IOException {
        var pluginYml = descriptor(PLUGIN_YML);
        var paperPluginYml = descriptor(PAPER_PLUGIN_YML);

        for (var key : List.of("name", "version", "main", "api-version", "description")) {
            assertThat(paperPluginYml.getString(key)).as(key).isNotBlank().isEqualTo(pluginYml.getString(key));
        }
        assertThat(pluginYml.getString("main")).isEqualTo(HusbandryPlugin.class.getName());
    }

    private YamlConfiguration descriptor(String name) throws IOException {
        try (var stream = getClass().getResourceAsStream("/" + name)) {
            assertThat(stream).as(name).isNotNull();
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }
}
