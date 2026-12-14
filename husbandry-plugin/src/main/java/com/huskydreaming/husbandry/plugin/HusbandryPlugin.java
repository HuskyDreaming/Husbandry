package com.huskydreaming.husbandry.plugin;

import com.huskydreaming.husbandry.bukkit.Husbandry;
import com.huskydreaming.husbandry.bukkit.server.ServerSupport;
import com.huskydreaming.husbandry.paper.PaperSupport;
import com.huskydreaming.husbandry.spigot.SpigotSupport;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Husbandry's entry point on Paper, Folia and Spigot. It starts {@link Husbandry} with the support for the server it
 * is on, and closes it when the server stops.
 *
 * <p>Not final, because MockBukkit subclasses the plugin class to load it in tests.
 */
public class HusbandryPlugin extends JavaPlugin {

    /** A class Paper and Folia have, and Spigot hasn't. */
    private static final String PAPER_ONLY_CLASS = "io.papermc.paper.threadedregions.scheduler.EntityScheduler";

    private @Nullable Husbandry husbandry;

    @Override
    public void onEnable() {
        husbandry = Husbandry.start(this, serverSupport());
        if (husbandry == null) {
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (husbandry != null) {
            husbandry.close();
            husbandry = null;
        }
    }

    /**
     * The support for the server Husbandry is on. Paper's classes are only loaded on Paper, so Spigot never sees them.
     */
    protected ServerSupport serverSupport() {
        return isPaper() ? PaperSupport.create(this) : SpigotSupport.create(this);
    }

    private static boolean isPaper() {
        try {
            Class.forName(PAPER_ONLY_CLASS, false, HusbandryPlugin.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException notPaper) {
            return false;
        }
    }
}
