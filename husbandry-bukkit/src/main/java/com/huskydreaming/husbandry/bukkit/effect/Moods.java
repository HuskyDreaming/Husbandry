package com.huskydreaming.husbandry.bukkit.effect;

import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.mood.MoodService;
import com.huskydreaming.husbandry.core.service.mood.Surroundings;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

/**
 * Has every animal Husbandry keeps look around itself now and then, so that its mood moves toward what it finds: the
 * ground its kind lives on in the wild, open sky, and room away from other animals. Each animal's checks are set going
 * as it appears, run on its own thread, so on Folia in its own region, and stop when it dies or its chunk unloads.
 */
@RequiredArgsConstructor
public final class Moods {

    /** The ground animals live on in the wild: where the game lets them spawn, which for most is grass. */
    private static final Tag<Material> GRASSLAND = Tag.ANIMALS_SPAWNABLE_ON;
    /** The kinds of animal that live on other ground as well: goats on stone and snow, rabbits on sand and snow. */
    private static final Map<EntityType, Tag<Material>> HOME_GROUND = Map.of(
            EntityType.GOAT, Tag.GOATS_SPAWNABLE_ON,
            EntityType.RABBIT, Tag.RABBITS_SPAWNABLE_ON);
    /** The sky light of a block with nothing between it and the sky but glass and the like. */
    private static final int OPEN_SKY = 15;
    /**
     * How far above and below an animal others crowd it, in blocks: a pen's own animals, but not those on the floor
     * above or below it.
     */
    private static final double CROWDING_HEIGHT = 2;

    private final Scheduling scheduling;
    private final MoodService moods;
    private final BukkitHolders holders;
    /** The animals with checks going, so none gets two. */
    private final Set<UUID> running = ConcurrentHashMap.newKeySet();

    /**
     * Sets the animal's checks going. The first comes at a random time within one interval, so the animals of a chunk
     * that just loaded don't all look around on the same tick.
     */
    public void apply(Entity entity) {
        if (!(entity instanceof Animals animal)) {
            return;
        }
        var id = entity.getUniqueId();
        if (!running.add(id)) {
            return;
        }
        long first = Ticks.of(moods.firstCheck());
        long every = Ticks.of(moods.rules().checkInterval());
        if (!scheduling.repeat(entity, first, every, () -> check(animal), () -> running.remove(id))) {
            // The animal was removed before its checks could start.
            running.remove(id);
        }
    }

    /** One look around: the animal's mood moves toward what it finds. */
    void check(Animals animal) {
        moods.settle(holders.animal(animal), surroundings(animal));
    }

    /** What the animal finds around itself now. */
    Surroundings surroundings(Animals animal) {
        var feet = animal.getLocation().getBlock();
        var home = HOME_GROUND.getOrDefault(animal.getType(), GRASSLAND);
        // A snow layer is where the animal's feet are. Other ground is the block under them.
        boolean homeGround = home.isTagged(feet.getType())
                || home.isTagged(feet.getRelative(BlockFace.DOWN).getType());
        boolean openSky = feet.getLightFromSky() >= OPEN_SKY;
        double radius = moods.rules().crowdingRadius();
        int neighbours = (int) animal.getNearbyEntities(radius, CROWDING_HEIGHT, radius).stream()
                .filter(Animals.class::isInstance)
                .count();
        return new Surroundings(homeGround, openSky, neighbours);
    }
}
