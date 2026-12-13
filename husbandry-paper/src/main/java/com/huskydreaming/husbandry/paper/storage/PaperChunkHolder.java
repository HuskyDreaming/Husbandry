package com.huskydreaming.husbandry.paper.storage;

import com.huskydreaming.husbandry.core.storage.holder.ChunkHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.Optional;
import org.bukkit.Chunk;

/** A chunk on Paper. Its data is stored on the chunk. */
record PaperChunkHolder(Chunk chunk, PdcTrees trees) implements ChunkHolder {

    @Override
    public Optional<DataTree> read(String name) {
        return trees.read(chunk.getPersistentDataContainer(), name);
    }

    @Override
    public void write(String name, DataTree tree) {
        trees.write(chunk.getPersistentDataContainer(), name, tree);
    }

    @Override
    public void remove(String name) {
        trees.remove(chunk.getPersistentDataContainer(), name);
    }

    @Override
    public String describe() {
        return "chunk " + chunk.getX() + ", " + chunk.getZ() + " in " + chunk.getWorld().getName();
    }
}
