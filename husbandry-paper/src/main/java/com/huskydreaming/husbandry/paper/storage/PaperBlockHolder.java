package com.huskydreaming.husbandry.paper.storage;

import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.Optional;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;

/**
 * A planted crop on Paper. Blocks can't hold data of their own, so the data is stored on the block's chunk, under a
 * name that includes the block's position inside the chunk.
 */
record PaperBlockHolder(Block block, PdcTrees trees) implements CropHolder {

    @Override
    public Optional<DataTree> read(String name) {
        return trees.read(chunkData(), positioned(name));
    }

    @Override
    public void write(String name, DataTree tree) {
        trees.write(chunkData(), positioned(name), tree);
    }

    @Override
    public void remove(String name) {
        trees.remove(chunkData(), positioned(name));
    }

    @Override
    public String describe() {
        return block.getType() + " at " + block.getX() + ", " + block.getY() + ", " + block.getZ()
                + " in " + block.getWorld().getName();
    }

    private PersistentDataContainer chunkData() {
        return block.getChunk().getPersistentDataContainer();
    }

    /** For example {@code strain.3.-60.12}: the name, then x, y and z inside the chunk. */
    private String positioned(String name) {
        return name + "." + (block.getX() & 15) + "." + block.getY() + "." + (block.getZ() & 15);
    }
}
