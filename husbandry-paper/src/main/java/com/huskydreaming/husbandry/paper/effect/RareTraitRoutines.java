package com.huskydreaming.husbandry.paper.effect;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.service.effect.DigFind;
import com.huskydreaming.husbandry.core.service.effect.RareTraitService;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Pig;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * What animals with some rare traits do on their own: a pig with the truffle snout digs things up, and a goat with the
 * sure foot regrows the horns it sheds. Each is set going as the animal appears, runs on the animal's own scheduler,
 * so on Folia in its own region, and stops when the animal dies or its chunk unloads.
 */
@RequiredArgsConstructor
public final class RareTraitRoutines {

    /** What each find is in the world. */
    private static final Map<DigFind, Material> FINDS = Map.of(
            DigFind.BROWN_MUSHROOM, Material.BROWN_MUSHROOM,
            DigFind.RED_MUSHROOM, Material.RED_MUSHROOM,
            DigFind.TREASURE, Material.EMERALD);
    private static final Sound DIG_SOUND = Sound.ENTITY_SNIFFER_DIGGING;
    private static final float DIG_VOLUME = 1.0f;
    private static final float DIG_PITCH = 1.0f;

    private final Plugin plugin;
    private final RareTraitService rareTraits;
    private final PaperHolders holders;
    /** The animals with a routine going, so none gets two. */
    private final Set<UUID> running = ConcurrentHashMap.newKeySet();

    /** Sets the animal's routine going, if these genes give it one. */
    public void apply(Entity entity, Livestock genes) {
        var rules = rareTraits.rules();
        if (entity instanceof Pig pig && rareTraits.digs(genes)) {
            start(pig, rules.digInterval(), () -> dig(pig));
        } else if (entity instanceof Goat goat && rareTraits.isSureFooted(genes)) {
            start(goat, rules.hornRegrowth(), () -> regrowHorn(goat));
        }
    }

    /** Tries digging, if the pig is grown and stands on dirt or grass, and drops whatever it finds. */
    void dig(Pig pig) {
        var ground = pig.getLocation().getBlock().getRelative(BlockFace.DOWN);
        if (!pig.isAdult() || !Tag.DIRT.isTagged(ground.getType())) {
            return;
        }
        rareTraits.dig(holders.animal(pig)).ifPresent(find -> {
            var world = pig.getWorld();
            world.dropItemNaturally(pig.getLocation(), ItemStack.of(FINDS.get(find)));
            world.playSound(pig, DIG_SOUND, DIG_VOLUME, DIG_PITCH);
        });
    }

    /** Gives a grown goat back one horn it has shed. */
    void regrowHorn(Goat goat) {
        if (!goat.isAdult()) {
            return;
        }
        if (!goat.hasLeftHorn()) {
            goat.setLeftHorn(true);
        } else if (!goat.hasRightHorn()) {
            goat.setRightHorn(true);
        }
    }

    private void start(Entity entity, Duration every, Runnable routine) {
        var id = entity.getUniqueId();
        if (!running.add(id)) {
            return;
        }
        var ticks = Ticks.of(every);
        var task = entity.getScheduler().runAtFixedRate(plugin, _ -> routine.run(), () -> running.remove(id),
                ticks, ticks);
        if (task == null) {
            // The animal was removed before the routine could start.
            running.remove(id);
        }
    }
}
