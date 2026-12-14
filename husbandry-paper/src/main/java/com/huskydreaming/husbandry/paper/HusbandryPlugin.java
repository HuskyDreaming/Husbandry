package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.DataAccessException;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.paper.config.BalanceConfig;
import com.huskydreaming.husbandry.paper.config.DatabaseConfig;
import com.huskydreaming.husbandry.paper.crop.StrainedSeeds;
import com.huskydreaming.husbandry.paper.effect.AnimalSizes;
import com.huskydreaming.husbandry.paper.effect.DoubleYolks;
import com.huskydreaming.husbandry.paper.effect.Laying;
import com.huskydreaming.husbandry.paper.effect.RareTraitRoutines;
import com.huskydreaming.husbandry.paper.effect.RichMilk;
import com.huskydreaming.husbandry.paper.ledger.LedgerGuard;
import com.huskydreaming.husbandry.paper.ledger.LedgerItem;
import com.huskydreaming.husbandry.paper.ledger.LedgerListener;
import com.huskydreaming.husbandry.paper.listener.ArrivalListener;
import com.huskydreaming.husbandry.paper.listener.BreedListener;
import com.huskydreaming.husbandry.paper.listener.CropListener;
import com.huskydreaming.husbandry.paper.listener.DeathListener;
import com.huskydreaming.husbandry.paper.listener.NameListener;
import com.huskydreaming.husbandry.paper.listener.ProduceListener;
import com.huskydreaming.husbandry.paper.listener.RareTraitListener;
import com.huskydreaming.husbandry.paper.listener.SoilListener;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.storage.PdcTrees;
import com.huskydreaming.husbandry.paper.text.Languages;
import java.io.IOException;
import java.nio.file.Files;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Husbandry's entry point on Paper and Folia. It builds {@link HusbandryCore}, connects it to Paper's events, and
 * closes it when the server stops.
 *
 * <p>Not final, because MockBukkit subclasses the plugin class to load it in tests.
 */
public class HusbandryPlugin extends JavaPlugin {

    /** A class only Folia has. */
    private static final String FOLIA_ONLY_CLASS = "io.papermc.paper.threadedregions.RegionizedServer";

    private @Nullable Languages languages;
    private @Nullable HusbandryCore core;
    private @Nullable LedgerItem ledgerItem;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        languages = startLanguages();
        var core = startCore();
        if (core == null) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        this.core = core;

        var ledgerItem = new LedgerItem(this);
        getServer().addRecipe(ledgerItem.recipe());
        this.ledgerItem = ledgerItem;

        var holders = new PaperHolders(new PdcTrees(this));
        var sizes = new AnimalSizes(this, core.effects(), holders);
        var events = getServer().getPluginManager();
        events.registerEvents(new BreedListener(this, core.breeding(), core.effects(), sizes, holders), this);
        events.registerEvents(new DeathListener(core.livestock(), holders), this);
        events.registerEvents(new NameListener(core.livestock(), holders), this);
        events.registerEvents(new LedgerListener(this, ledgerItem, core.ledger(), sizes, holders), this);
        events.registerEvents(new LedgerGuard(ledgerItem), this);
        var richMilk = new RichMilk(core.rareTraits());
        var routines = new RareTraitRoutines(this, core.rareTraits(), holders);
        var arrivals = new ArrivalListener(core.livestock(), sizes, new Laying(core.effects()), routines, holders);
        events.registerEvents(arrivals, this);
        events.registerEvents(new ProduceListener(this, core.effects(), richMilk, holders), this);
        events.registerEvents(new RareTraitListener(core.rareTraits(), richMilk, new DoubleYolks(this), holders), this);
        var seeds = new StrainedSeeds(core.crops(), holders);
        events.registerEvents(new CropListener(this, core.crops(), core.soil(), seeds, holders), this);
        events.registerEvents(new SoilListener(core.soil(), holders), this);
        // Folia loads no chunks before plugins start, and has no main thread to walk the worlds from.
        if (!isFolia()) {
            arrivals.welcome(getServer().getWorlds());
        }
    }

    @Override
    public void onDisable() {
        if (ledgerItem != null) {
            getServer().removeRecipe(ledgerItem.recipeKey());
            ledgerItem = null;
        }
        if (core != null) {
            core.close();
            core = null;
        }
        if (languages != null) {
            languages.close();
            languages = null;
        }
    }

    /** Puts the English Husbandry comes with in its lang folder, as a model for other languages, then reads them all. */
    private Languages startLanguages() {
        var folder = getDataFolder().toPath().resolve(Languages.FOLDER);
        if (!Files.exists(folder.resolve(Languages.ENGLISH + Languages.EXTENSION))) {
            saveResource(Languages.ENGLISH_RESOURCE, false);
        }
        var config = getConfig();
        return Languages.load(folder, config.getString(Languages.CONFIG_LANGUAGE, Languages.ENGLISH),
                config.getBoolean(Languages.CONFIG_PLAYER_LANGUAGES, true), getSLF4JLogger());
    }

    /**
     * Connects to the database now, so a mistake in config.yml or an unreachable database stops the plugin at
     * startup with a clear message, instead of surfacing later in the middle of play.
     */
    private @Nullable HusbandryCore startCore() {
        DatabaseSettings database;
        try {
            database = DatabaseConfig.read(getConfig().getConfigurationSection(DatabaseConfig.SECTION));
        } catch (IllegalArgumentException exception) {
            getSLF4JLogger().error("config.yml has a mistake in '{}': {}. Fix it and restart the server.",
                    DatabaseConfig.SECTION, exception.getMessage());
            return null;
        }
        var settings = readBalance();
        if (settings == null) {
            return null;
        }
        try {
            return HusbandryCore.start(new PaperPlatform(this), database, settings);
        } catch (DataAccessException exception) {
            getSLF4JLogger().error("Husbandry can't use its database, so it won't start: {}",
                    exception.getMessage(), exception);
            return null;
        }
    }

    /**
     * Reads {@value BalanceConfig#FILE}, first writing the one Husbandry comes with if the server has none, so that
     * servers which already have a config.yml get it too.
     *
     * @return the settings to play by, or null if the file can't be read or has a mistake, which is logged
     */
    private @Nullable CoreSettings readBalance() {
        var path = getDataFolder().toPath().resolve(BalanceConfig.FILE);
        if (!Files.exists(path)) {
            saveResource(BalanceConfig.FILE, false);
        }
        var file = new YamlConfiguration();
        try {
            file.load(path.toFile());
        } catch (IOException | InvalidConfigurationException exception) {
            getSLF4JLogger().error("Husbandry can't read {}: {}. Fix it and restart the server.", BalanceConfig.FILE,
                    exception.getMessage());
            return null;
        }
        try {
            return BalanceConfig.read(file, setting -> getSLF4JLogger().warn(
                    "{} has '{}', which isn't one of Husbandry's settings, so it does nothing. Check its spelling.",
                    BalanceConfig.FILE, setting));
        } catch (IllegalArgumentException exception) {
            getSLF4JLogger().error("{} has a mistake: {}. Fix it and restart the server.", BalanceConfig.FILE,
                    exception.getMessage());
            return null;
        }
    }

    private static boolean isFolia() {
        try {
            Class.forName(FOLIA_ONLY_CLASS);
            return true;
        } catch (ClassNotFoundException notFolia) {
            return false;
        }
    }
}
