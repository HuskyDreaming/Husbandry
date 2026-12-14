package com.huskydreaming.husbandry.core.storage.holder;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Keeps data trees in memory, standing in for an animal, crop, seed or block of farmland in tests. Its species only
 * matters when it stands in for an animal.
 */
public final class MemoryHolder implements AnimalHolder, CropHolder, SoilHolder {

    private final UUID id;
    private final String species;
    private final Map<String, DataTree> trees = new HashMap<>();
    private @Nullable String name;
    private boolean damaged;

    /** A sheep. */
    public MemoryHolder(UUID id) {
        this(id, "sheep");
    }

    public MemoryHolder(UUID id, String species) {
        this.id = id;
        this.species = species;
    }

    /** Puts a name tag on it, or takes it off with null. */
    public MemoryHolder name(@Nullable String name) {
        this.name = name;
        return this;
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
    public @Nullable String name() {
        return name;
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
