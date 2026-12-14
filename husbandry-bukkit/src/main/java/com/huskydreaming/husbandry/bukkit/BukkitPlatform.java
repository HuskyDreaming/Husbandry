package com.huskydreaming.husbandry.bukkit;

import com.huskydreaming.husbandry.core.Platform;
import java.nio.file.Path;
import java.util.concurrent.Executor;
import org.slf4j.Logger;

/**
 * What a Bukkit server gives Husbandry's core: the plugin's data folder, its logger and the server's scheduler.
 *
 * @param backgroundExecutor the server's own scheduler, which cancels the plugin's tasks when the plugin stops
 */
public record BukkitPlatform(Path dataFolder, Logger logger, Executor backgroundExecutor) implements Platform {
}
