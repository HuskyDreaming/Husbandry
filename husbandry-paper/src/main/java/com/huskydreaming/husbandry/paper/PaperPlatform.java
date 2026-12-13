package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.core.Platform;
import java.nio.file.Path;
import java.util.concurrent.Executor;
import lombok.RequiredArgsConstructor;
import org.bukkit.plugin.Plugin;
import org.slf4j.Logger;

/** What Paper and Folia give Husbandry: the plugin's data folder, its logger and the server's scheduler. */
@RequiredArgsConstructor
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

    /**
     * Paper's async scheduler. Unlike the older Bukkit scheduler, it also works on Folia, and the server cancels the
     * plugin's tasks when the plugin stops.
     */
    @Override
    public Executor backgroundExecutor() {
        return task -> plugin.getServer().getAsyncScheduler().runNow(plugin, _ -> task.run());
    }
}
