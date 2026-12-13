package com.huskydreaming.husbandry.paper.storage;

import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import com.huskydreaming.husbandry.paper.text.PlainNames;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Entity;
import org.jspecify.annotations.Nullable;

/** An animal on Paper. Its data is stored on the entity. */
record PaperAnimalHolder(Entity entity, PdcTrees trees) implements AnimalHolder {

    @Override
    public UUID id() {
        return entity.getUniqueId();
    }

    @Override
    public String species() {
        return entity.getType().key().value();
    }

    @Override
    public @Nullable String name() {
        return PlainNames.of(entity.customName());
    }

    @Override
    public Optional<DataTree> read(String name) {
        return trees.read(entity.getPersistentDataContainer(), name);
    }

    @Override
    public void write(String name, DataTree tree) {
        trees.write(entity.getPersistentDataContainer(), name, tree);
    }

    @Override
    public void remove(String name) {
        trees.remove(entity.getPersistentDataContainer(), name);
    }

    @Override
    public String describe() {
        return entity.getType() + " " + entity.getUniqueId();
    }
}
