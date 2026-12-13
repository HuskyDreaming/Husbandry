package com.huskydreaming.husbandry.core.storage.holder;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps data trees in memory, standing in for an animal, chunk, crop or seed in tests. Its species only matters when it
 * stands in for an animal.
 */
public final class MemoryHolder implements AnimalHolder, ChunkHolder, CropHolder {

    private final UUID id;
    private final String species;
    private final Map<String, DataTree> trees = new HashMap<>();
    private boolean damaged;

    /** A sheep. */
    public MemoryHolder(UUID id) {
        this(id, "sheep");
    }

    public MemoryHolder(UUID id, String species) {
        this.id = id;
        this.species = species;
    }

    /** From now on, reading fails as if the stored data were unreadable. */
    public void damage() {
        damaged = true;
    }

    public Map<String, DataTree> trees() {
        return trees;
    }

    @Override
    public UUID id() {
        return id;
    }

    @Override
    public String species() {
        return species;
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
