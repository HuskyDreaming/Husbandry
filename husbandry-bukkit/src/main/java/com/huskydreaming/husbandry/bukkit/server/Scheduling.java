package com.huskydreaming.husbandry.bukkit.server;

import java.util.concurrent.Executor;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;

/**
 * The server's scheduler, which Husbandry runs all its later and repeated work on, as it starts no threads of its own.
 * On Folia, each region of a world has a thread of its own, so work on an entity runs on the thread of the region it
 * is in.
 */
public interface Scheduling {

    /** Runs work off the server's main thread. */
    Executor background();

    /** Runs the task on the entity's own thread a tick from now, unless the entity is gone by then. */
    void nextTick(Entity entity, Runnable task);

    /**
     * Runs the routine on the entity's own thread every this many ticks, starting that many ticks from now, until the
     * entity dies or its chunk unloads. Then runs {@code stopped}.
     *
     * @return false if the entity is already gone, so the routine never starts
     */
    default boolean repeat(Entity entity, long ticks, Runnable routine, Runnable stopped) {
        return repeat(entity, ticks, ticks, routine, stopped);
    }

    /**
     * As {@link #repeat(Entity, long, Runnable, Runnable)}, with the first run {@code delay} ticks from now rather than
     * a whole {@code ticks}. An entity can have several routines running at once.
     */
    boolean repeat(Entity entity, long delay, long ticks, Runnable routine, Runnable stopped);

    /** Whether this thread may touch the block. On Folia, only the thread of the block's region may. */
    boolean owns(Block block);

    /** Whether one main thread runs every world, as on Paper and Spigot but not Folia. */
    boolean hasMainThread();
}
