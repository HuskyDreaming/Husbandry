package com.huskydreaming.husbandry.paper;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Stage;
import com.huskydreaming.husbandry.core.inject.CoreModule;
import com.huskydreaming.husbandry.core.repository.sql.Database;
import com.huskydreaming.husbandry.paper.inject.PaperModule;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;

/**
 * Husbandry's entry point on Paper and Folia. It only starts and stops Husbandry; everything else is built by Guice
 * from {@link CoreModule} and {@link PaperModule}.
 *
 * <p>Not final, because MockBukkit subclasses the plugin class to load it in tests.
 */
public class HusbandryPlugin extends JavaPlugin {

    private @Nullable Injector injector;

    @Override
    public void onEnable() {
        // PRODUCTION builds every singleton now, so a problem such as an unreadable database stops the plugin at
        // startup instead of surfacing later in the middle of play.
        injector = Guice.createInjector(Stage.PRODUCTION, new CoreModule(), new PaperModule(this));
    }

    @Override
    public void onDisable() {
        if (injector != null) {
            injector.getInstance(Database.class).close();
            injector = null;
        }
    }
}
