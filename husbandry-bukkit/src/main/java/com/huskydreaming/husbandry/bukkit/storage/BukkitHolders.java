package com.huskydreaming.husbandry.bukkit.storage;

import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import com.huskydreaming.husbandry.core.storage.holder.SoilHolder;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

/**
 * Wraps the server's entities, blocks and items as data holders, so the core repositories can store data on them.
 *
 * <p>On Folia, only use a holder on the thread that owns its region, as with any other access to that entity or
 * block.
 */
@RequiredArgsConstructor
public final class BukkitHolders {

    private final PdcTrees trees;

    public AnimalHolder animal(Entity entity) {
        return new BukkitAnimalHolder(entity, trees);
    }

    /** A planted crop. */
    public CropHolder crop(Block block) {
        return new BukkitBlockHolder(block, trees);
    }

    /** A block of farmland, which keeps its soil even when it dries out to dirt and is tilled again. */
    public SoilHolder soil(Block farmland) {
        return new BukkitBlockHolder(farmland, trees);
    }

    /** A seed item. Saving changes this stack; if it is a copy, put it back where it came from. */
    public CropHolder seed(ItemStack item) {
        return new BukkitItemHolder(item, trees);
    }
}
