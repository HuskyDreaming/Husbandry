package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.core.HusbandryCore;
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
        // Opening the database here means a problem such as an unreadable file stops the plugin at startup, instead
        // of surfacing later in the middle of play.
        var core = HusbandryCore.start(new PaperPlatform(this));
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
}
