package com.huskydreaming.husbandry.paper.storage;

import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import com.huskydreaming.husbandry.core.storage.holder.SoilHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.Optional;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;

/**
 * A planted crop or a block of farmland on Paper. Blocks can't hold data of their own, so the data is stored on the
 * block's chunk, under a name that includes the block's position inside the chunk.
 */
record PaperBlockHolder(Block block, PdcTrees trees) implements CropHolder, SoilHolder {

    private static final String SEPARATOR = ".";
    /** Keeps the low 4 bits of a block's x or z: its place inside its 16-block-wide chunk. */
    private static final int IN_CHUNK = 15;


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
        return name + SEPARATOR + (block.getX() & IN_CHUNK) + SEPARATOR + block.getY() + SEPARATOR
                + (block.getZ() & IN_CHUNK);
    }
}
