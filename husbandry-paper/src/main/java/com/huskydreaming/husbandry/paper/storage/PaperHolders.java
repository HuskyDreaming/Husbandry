package com.huskydreaming.husbandry.paper.storage;

import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import com.huskydreaming.husbandry.core.storage.holder.ChunkHolder;
import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

/**
 * Wraps Paper's entities, chunks, blocks and items as data holders, so the core repositories can store data on them.
 *
 * <p>On Folia, only use a holder on the thread that owns its region, as with any other access to that entity, chunk
 * or block.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class PaperHolders {

    private final PdcTrees trees;

    public AnimalHolder animal(Entity entity) {
        return new PaperAnimalHolder(entity, trees);
    }

    public ChunkHolder chunk(Chunk chunk) {
        return new PaperChunkHolder(chunk, trees);
    }

    /** A planted crop. */
    public CropHolder crop(Block block) {
        return new PaperBlockHolder(block, trees);
    }

    /** A seed item. Saving changes this stack; if it is a copy, put it back where it came from. */
    public CropHolder seed(ItemStack item) {
        return new PaperItemHolder(item, trees);
    }
}
