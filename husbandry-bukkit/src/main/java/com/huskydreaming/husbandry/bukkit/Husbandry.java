package com.huskydreaming.husbandry.bukkit;

import com.huskydreaming.husbandry.bukkit.config.BalanceConfig;
import com.huskydreaming.husbandry.bukkit.config.DatabaseConfig;
import com.huskydreaming.husbandry.bukkit.config.MissingSettings;
import com.huskydreaming.husbandry.bukkit.crop.StrainedSeeds;
import com.huskydreaming.husbandry.bukkit.effect.AnimalSizes;
import com.huskydreaming.husbandry.bukkit.effect.DoubleYolks;
import com.huskydreaming.husbandry.bukkit.effect.Laying;
import com.huskydreaming.husbandry.bukkit.effect.Moods;
import com.huskydreaming.husbandry.bukkit.effect.RareTraitRoutines;
import com.huskydreaming.husbandry.bukkit.effect.RichMilk;
import com.huskydreaming.husbandry.bukkit.ledger.LedgerGuard;
import com.huskydreaming.husbandry.bukkit.ledger.LedgerItem;
import com.huskydreaming.husbandry.bukkit.ledger.LedgerListener;
import com.huskydreaming.husbandry.bukkit.listener.ArrivalListener;
import com.huskydreaming.husbandry.bukkit.listener.BreedListener;
import com.huskydreaming.husbandry.bukkit.listener.CropListener;
import com.huskydreaming.husbandry.bukkit.listener.DeathListener;
import com.huskydreaming.husbandry.bukkit.listener.MoodListener;
import com.huskydreaming.husbandry.bukkit.listener.ProduceListener;
import com.huskydreaming.husbandry.bukkit.listener.RareTraitListener;
import com.huskydreaming.husbandry.bukkit.listener.SoilListener;
import com.huskydreaming.husbandry.bukkit.server.ItemText;
import com.huskydreaming.husbandry.bukkit.server.ServerEvents;
import com.huskydreaming.husbandry.bukkit.server.ServerSupport;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.bukkit.text.Languages;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.DataAccessException;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Husbandry while it runs on a Bukkit server: its languages, its core and the Ledger's recipe, with Husbandry's
 * listeners connecting them to the server's events. The plugin starts one when it is enabled, with the support for the
 * kind of server it is on, and closes it when it stops.
 */
public final class Husbandry implements AutoCloseable {

    /** The name Bukkit gives a plugin's settings file, in the plugin's folder and in its jar. */
    private static final String CONFIG_FILE = "config.yml";

    private final JavaPlugin plugin;
    private final Languages languages;
    private final HusbandryCore core;
    private final LedgerItem ledgerItem;

    private Husbandry(JavaPlugin plugin, Languages languages, HusbandryCore core, LedgerItem ledgerItem) {
        this.plugin = plugin;
        this.languages = languages;
        this.core = core;
        this.ledgerItem = ledgerItem;
    }

    /**
     * Reads Husbandry's files, connects to its database and starts listening to the server.
     *
     * @return Husbandry, running, or null if a file has a mistake or the database can't be used, which is logged
     */
    public static @Nullable Husbandry start(JavaPlugin plugin, ServerSupport server) {
        var logger = server.logger();
        plugin.saveDefaultConfig();
        addMissingSettings(plugin, CONFIG_FILE, logger);
        var languages = startLanguages(plugin, logger);
        var core = startCore(plugin, server);
        if (core == null) {
            languages.close();
            return null;
        }
        var itemText = server.itemText(languages.serverLocale());
        var ledgerItem = new LedgerItem(plugin, itemText);
        plugin.getServer().addRecipe(ledgerItem.recipe());
        var husbandry = new Husbandry(plugin, languages, core, ledgerItem);
        husbandry.listen(server, itemText);
        logger.info("Running on {}", server.name());
        return husbandry;
    }

    /** Takes the Ledger's recipe away, finishes the database's work and forgets the languages. */
    @Override
    public void close() {
        plugin.getServer().removeRecipe(ledgerItem.recipeKey());
        core.close();
        languages.close();
    }

    private void listen(ServerSupport server, ItemText itemText) {
        var scheduling = server.scheduling();
        var messages = server.messages();
        var holders = new BukkitHolders(new PdcTrees(plugin));
        var sizes = new AnimalSizes(plugin, core.effects(), holders);
        var richMilk = new RichMilk(core.rareTraits(), itemText);
        var doubleYolks = new DoubleYolks(plugin, itemText);
        var laying = new Laying(core.effects(), server.eggTimer(core.effects()), scheduling, holders);
        var routines = new RareTraitRoutines(scheduling, core.rareTraits(), holders);
        var moods = new Moods(scheduling, core.moods(), holders);
        var arrivals = new ArrivalListener(core.livestock(), sizes, laying, routines, moods, holders);

        var events = plugin.getServer().getPluginManager();
        events.registerEvents(new BreedListener(scheduling, messages, core.breeding(), core.effects(), sizes, holders),
                plugin);
        events.registerEvents(new DeathListener(core.livestock(), holders), plugin);
        events.registerEvents(new LedgerListener(scheduling, messages, server.logger(), ledgerItem, core.ledger(),
                sizes, holders), plugin);
        events.registerEvents(new LedgerGuard(ledgerItem), plugin);
        events.registerEvents(arrivals, plugin);
        events.registerEvents(new ProduceListener(core.effects(), laying, richMilk, scheduling, messages, holders),
                plugin);
        events.registerEvents(new RareTraitListener(core.rareTraits(), richMilk, doubleYolks, holders), plugin);
        events.registerEvents(new MoodListener(core.moods(), messages, holders), plugin);
        var seeds = new StrainedSeeds(core.crops(), holders, itemText);
        events.registerEvents(new CropListener(scheduling, core.crops(), core.soil(), seeds, holders), plugin);
        events.registerEvents(new SoilListener(core.soil(), holders), plugin);
        var serverEvents = new ServerEvents(core.livestock(), core.crops(), core.effects(), core.rareTraits(),
                doubleYolks, holders);
        for (var listener : server.listeners(serverEvents)) {
            events.registerEvents(listener, plugin);
        }
        if (scheduling.hasMainThread()) {
            // Folia loads no chunks before plugins start, and has no main thread to walk the worlds from.
            arrivals.welcome(plugin.getServer().getWorlds());
        }
    }

    /** Puts the English Husbandry comes with in its lang folder, as a model for other languages, then reads them all. */
    private static Languages startLanguages(JavaPlugin plugin, Logger logger) {
        var folder = plugin.getDataFolder().toPath().resolve(Languages.FOLDER);
        if (!Files.exists(folder.resolve(Languages.ENGLISH + Languages.EXTENSION))) {
            plugin.saveResource(Languages.ENGLISH_RESOURCE, false);
        }
        addMissingSettings(plugin, Languages.ENGLISH_RESOURCE, logger);
        var config = plugin.getConfig();
        return Languages.load(folder, config.getString(Languages.CONFIG_LANGUAGE, Languages.ENGLISH),
                config.getBoolean(Languages.CONFIG_PLAYER_LANGUAGES, true), logger);
    }

    /**
     * Connects to the database now, so a mistake in config.yml or an unreachable database stops the plugin at
     * startup with a clear message, instead of surfacing later in the middle of play.
     */
    private static @Nullable HusbandryCore startCore(JavaPlugin plugin, ServerSupport server) {
        var logger = server.logger();
        DatabaseSettings database;
        try {
            database = DatabaseConfig.read(plugin.getConfig().getConfigurationSection(DatabaseConfig.SECTION));
        } catch (IllegalArgumentException exception) {
            logger.error("config.yml has a mistake in '{}': {}. Fix it and restart the server.",
                    DatabaseConfig.SECTION, exception.getMessage());
            return null;
        }
        var settings = readBalance(plugin, logger);
        if (settings == null) {
            return null;
        }
        var platform = new BukkitPlatform(plugin.getDataFolder().toPath(), logger,
                server.scheduling().background());
        try {
            return HusbandryCore.start(platform, database, settings);
        } catch (DataAccessException exception) {
            logger.error("Husbandry can't use its database, so it won't start: {}", exception.getMessage(),
                    exception);
            return null;
        }
    }

    /**
     * Adds to the server's copy of one of Husbandry's files what this version of Husbandry has new, such as a new
     * setting, with Husbandry's value and comments, and says what it added. Nothing else in the file changes. Other
     * languages' files are left alone, as the server owner writes those, and English fills in what they leave out.
     *
     * @param resource the file's path, in Husbandry's folder and in the plugin jar
     */
    private static void addMissingSettings(JavaPlugin plugin, String resource, Logger logger) {
        var file = plugin.getDataFolder().toPath().resolve(resource);
        try (var shipped = plugin.getResource(resource)) {
            if (shipped == null || !Files.isRegularFile(file)) {
                return;
            }
            var outcome = MissingSettings.addTo(file, new String(shipped.readAllBytes(), StandardCharsets.UTF_8));
            if (outcome.changed()) {
                logger.info("Added what this version of Husbandry has new to {}, with its comments: {}", resource,
                        String.join(", ", outcome.added()));
            }
            for (var setting : outcome.left()) {
                logger.warn("{} has no '{}', and Husbandry couldn't add it without changing the rest of the file, so "
                        + "it uses Husbandry's own value. Copy it in by hand to change it.", resource, setting);
            }
        } catch (IOException exception) {
            logger.warn("Husbandry couldn't add what's new to {}: {}", resource, exception.getMessage());
        }
    }

    /**
     * Reads {@value BalanceConfig#FILE}, first writing the one Husbandry comes with if the server has none, so that
     * servers which already have a config.yml get it too.
     *
     * @return the settings to play by, or null if the file can't be read or has a mistake, which is logged
     */
    private static @Nullable CoreSettings readBalance(JavaPlugin plugin, Logger logger) {
        var path = plugin.getDataFolder().toPath().resolve(BalanceConfig.FILE);
        if (!Files.exists(path)) {
            plugin.saveResource(BalanceConfig.FILE, false);
        }
        addMissingSettings(plugin, BalanceConfig.FILE, logger);
        var file = new YamlConfiguration();
        try {
            file.load(path.toFile());
        } catch (IOException | InvalidConfigurationException exception) {
            logger.error("Husbandry can't read {}: {}. Fix it and restart the server.", BalanceConfig.FILE,
                    exception.getMessage());
            return null;
        }
        try {
            return BalanceConfig.read(file, setting -> logger.warn(
                    "{} has '{}', which isn't one of Husbandry's settings, so it does nothing. Check its spelling.",
                    BalanceConfig.FILE, setting));
        } catch (IllegalArgumentException exception) {
            logger.error("{} has a mistake: {}. Fix it and restart the server.", BalanceConfig.FILE,
                    exception.getMessage());
            return null;
        }
    }
}
