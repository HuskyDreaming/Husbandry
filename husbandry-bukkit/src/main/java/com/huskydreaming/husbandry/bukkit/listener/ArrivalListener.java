package com.huskydreaming.husbandry.bukkit.listener;

import com.huskydreaming.husbandry.bukkit.effect.AnimalSizes;
import com.huskydreaming.husbandry.bukkit.effect.Laying;
import com.huskydreaming.husbandry.bukkit.effect.Moods;
import com.huskydreaming.husbandry.bukkit.effect.RareTraitRoutines;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.world.EntitiesLoadEvent;

/**
 * Gives every animal Husbandry keeps its genes and its size the moment it appears, so neither changes later in front
 * of a player, stops roosters laying, and sets going what animals do on their own: looking around themselves, which
 * changes their mood, and what some rare traits do. The genes are saved on the animal only; the studbook hears of it
 * once it breeds or gets a name.
 */
@RequiredArgsConstructor
public final class ArrivalListener implements Listener {

    private final LivestockService livestock;
    private final AnimalSizes sizes;
    private final Laying laying;
    private final RareTraitRoutines routines;
    private final Moods moods;
    private final BukkitHolders holders;

    /**
     * An animal spawning, hatching or being spawned by an egg or command. Runs last, so a spawn another plugin cancels
     * is left alone. A newborn already has its genes from its parents by now, and keeps them.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        arrive(event.getEntity());
    }

    /**
     * The animals in a chunk that just loaded: ones already in the world, and ones placed when the chunk was
     * generated, which appear without a spawn event.
     */
    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        event.getEntities().forEach(this::arrive);
    }

    /**
     * Gives genes to the animals that were already loaded when Husbandry started, such as those in the spawn chunks,
     * which the server loads before any plugin and keeps loaded. Only call it on the main thread, as during startup,
     * and not on Folia, which has none.
     */
    public void welcome(Collection<World> worlds) {
        worlds.forEach(world -> world.getEntities().forEach(this::arrive));
    }

    private void arrive(Entity entity) {
        livestock.track(holders.animal(entity)).ifPresent(genes -> {
            sizes.apply(entity, genes);
            laying.apply(entity, genes);
            routines.apply(entity, genes);
            moods.apply(entity);
        });
    }
}
