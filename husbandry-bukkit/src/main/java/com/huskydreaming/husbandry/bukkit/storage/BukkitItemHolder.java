package com.huskydreaming.husbandry.bukkit.storage;

import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;

/** A seed item. Its data is stored on the item stack, so writing changes the stack this holder wraps. */
record BukkitItemHolder(ItemStack item, PdcTrees trees) implements CropHolder {

    @Override
    public Optional<DataTree> read(String name) {
        var meta = item.getItemMeta();
        return meta == null ? Optional.empty() : trees.read(meta.getPersistentDataContainer(), name);
    }

    @Override
    public void write(String name, DataTree tree) {
        edit(container -> trees.write(container, name, tree));
    }

    @Override
    public void remove(String name) {
        edit(container -> trees.remove(container, name));
    }

    @Override
    public String describe() {
        return item.getType() + " item";
    }

    private void edit(Consumer<PersistentDataContainer> change) {
        var meta = item.getItemMeta();
        if (meta == null) {
            throw new IllegalStateException("Can't store data on " + describe());
        }
        change.accept(meta.getPersistentDataContainer());
        item.setItemMeta(meta);
    }
}
