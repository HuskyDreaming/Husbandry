package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.core.Platform;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.bukkit.plugin.Plugin;
import org.slf4j.Logger;

/** What Paper and Folia give Husbandry: the plugin's data folder and its logger. */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PaperPlatform implements Platform {

    private final Plugin plugin;

    @Override
    public Path dataFolder() {
        return plugin.getDataFolder().toPath();
    }

    @Override
    public Logger logger() {
        return plugin.getSLF4JLogger();
    }
}
