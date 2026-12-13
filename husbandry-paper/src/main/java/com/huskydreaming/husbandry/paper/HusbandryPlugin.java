package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.DataAccessException;
import com.huskydreaming.husbandry.core.database.DatabaseSettings;
import com.huskydreaming.husbandry.paper.config.DatabaseConfig;
import com.huskydreaming.husbandry.paper.listener.BreedListener;
import com.huskydreaming.husbandry.paper.listener.DeathListener;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.storage.PdcTrees;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Husbandry's entry point on Paper and Folia. It builds {@link HusbandryCore}, connects it to Paper's events, and
 * closes it when the server stops.
 *
 * <p>Not final, because MockBukkit subclasses the plugin class to load it in tests.
 */
public class HusbandryPlugin extends JavaPlugin {

    private @Nullable HusbandryCore core;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        var core = startCore();
        if (core == null) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        this.core = core;

        var holders = new PaperHolders(new PdcTrees(this));
        var events = getServer().getPluginManager();
        events.registerEvents(new BreedListener(core.breeding(), holders), this);
        events.registerEvents(new DeathListener(core.livestock(), holders), this);
    }

    @Override
    public void onDisable() {
        if (core != null) {
            core.close();
            core = null;
        }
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
        try {
            return HusbandryCore.start(new PaperPlatform(this), database);
        } catch (DataAccessException exception) {
            getSLF4JLogger().error("Husbandry can't use its database, so it won't start: {}",
                    exception.getMessage(), exception);
            return null;
        }
    }
}
