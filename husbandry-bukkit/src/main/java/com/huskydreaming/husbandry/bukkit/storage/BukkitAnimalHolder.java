package com.huskydreaming.husbandry.bukkit.storage;

import com.huskydreaming.husbandry.bukkit.text.GameIds;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.jspecify.annotations.Nullable;

/** An animal. Its data is stored on the entity. */
record BukkitAnimalHolder(Entity entity, PdcTrees trees) implements AnimalHolder {

    @Override
    public UUID id() {
        return entity.getUniqueId();
    }

    @Override
    public String species() {
        return GameIds.of(entity.getType());
    }

    /** Its name tag's words, without colors or surrounding spaces, or null if it has none or it is blank. */
    @Override
    public @Nullable String name() {
        var name = entity.getCustomName();
        if (name == null) {
            return null;
        }
        var text = ChatColor.stripColor(name).strip();
        return text.isEmpty() ? null : text;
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
