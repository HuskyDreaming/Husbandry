package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import java.util.concurrent.Executor;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

/**
 * Paper's schedulers, which also work on Folia: an async one, and one for each entity, which runs its tasks on the
 * thread of the entity's region. The server cancels the plugin's tasks when the plugin stops.
 */
@RequiredArgsConstructor
final class PaperScheduling implements Scheduling {

    private final Plugin plugin;
    private final boolean folia;

    @Override
    public Executor background() {
        return task -> plugin.getServer().getAsyncScheduler().runNow(plugin, _ -> task.run());
    }

    @Override
    public void nextTick(Entity entity, Runnable task) {
        entity.getScheduler().run(plugin, _ -> task.run(), null);
    }

    /** The entity's scheduler retires its tasks when the entity is removed, which unloading its chunk does too. */
    @Override
    public boolean repeat(Entity entity, long delay, long ticks, Runnable routine, Runnable stopped) {
        return entity.getScheduler().runAtFixedRate(plugin, _ -> routine.run(), stopped, delay, ticks) != null;
    }

    @Override
    public boolean owns(Block block) {
        return plugin.getServer().isOwnedByCurrentRegion(block);
    }

    @Override
    public boolean hasMainThread() {
        return !folia;
    }
}
