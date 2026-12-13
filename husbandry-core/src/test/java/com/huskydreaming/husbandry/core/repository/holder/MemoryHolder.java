package com.huskydreaming.husbandry.core.repository.holder;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import com.huskydreaming.husbandry.core.storage.holder.ChunkHolder;
import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Keeps data trees in memory, standing in for an animal, chunk, crop or seed in tests. */
final class MemoryHolder implements AnimalHolder, ChunkHolder, CropHolder {

    private final UUID id;
    private final Map<String, DataTree> trees = new HashMap<>();
    private boolean damaged;

    MemoryHolder(UUID id) {
        this.id = id;
    }

    /** From now on, reading fails as if the stored data were unreadable. */
    void damage() {
        damaged = true;
    }

    Map<String, DataTree> trees() {
        return trees;
    }

    @Override
    public UUID id() {
        return id;
    }

    @Override
    public Optional<DataTree> read(String name) {
        if (damaged) {
            throw new CorruptDataException("damaged on purpose");
        }
        return Optional.ofNullable(trees.get(name));
    }

    @Override
    public void write(String name, DataTree tree) {
        trees.put(name, tree);
    }

    @Override
    public void remove(String name) {
        trees.remove(name);
    }

    @Override
    public String describe() {
        return "memory holder " + id;
    }
}
