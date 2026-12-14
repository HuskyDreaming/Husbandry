package com.huskydreaming.husbandry.spigot;

import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Spigot's one scheduler. Every world runs on the main thread, so the tasks for an entity run there too, and each
 * checks first that the entity is still in its world. The server cancels the plugin's tasks when the plugin stops.
 */
final class SpigotScheduling implements Scheduling, Listener {

    private final Plugin plugin;
    /** The routines running for each entity, and what to do when each stops. Only touched on the main thread. */
    private final Map<UUID, Routine> routines = new HashMap<>();

    SpigotScheduling(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Executor background() {
        return task -> plugin.getServer().getScheduler().runTaskAsynchronously(plugin, task);
    }

    @Override
    public void nextTick(Entity entity, Runnable task) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (entity.isValid()) {
                task.run();
            }
        });
    }

    /**
     * Runs the routine until the entity leaves its world, which unloading its chunk does too. Only one routine runs for
     * each entity at a time.
     */
    @Override
    public boolean repeat(Entity entity, long ticks, Runnable routine, Runnable stopped) {
        var id = entity.getUniqueId();
        if (!entity.isValid() || routines.containsKey(id)) {
            return false;
        }
        var task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (entity.isValid()) {
                routine.run();
            } else {
                stop(id);
            }
        }, ticks, ticks);
        routines.put(id, new Routine(task, stopped));
        return true;
    }

    /** An entity leaving its world, such as an animal dying or its chunk unloading. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EntityRemoveEvent event) {
        stop(event.getEntity().getUniqueId());
    }

    /** Spigot runs every world on the one main thread, where all of Husbandry's listeners run. */
    @Override
    public boolean owns(Block block) {
        return true;
    }

    @Override
    public boolean hasMainThread() {
        return true;
    }

    private void stop(UUID id) {
        var routine = routines.remove(id);
        if (routine != null) {
            routine.task().cancel();
            routine.stopped().run();
        }
    }

    private record Routine(BukkitTask task, Runnable stopped) {}
}
