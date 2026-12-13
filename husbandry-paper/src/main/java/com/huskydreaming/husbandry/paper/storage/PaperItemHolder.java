package com.huskydreaming.husbandry.paper.storage;

import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;

/** A seed item on Paper. Its data is stored on the item stack, so writing changes the stack this holder wraps. */
record PaperItemHolder(ItemStack item, PdcTrees trees) implements CropHolder {

    @Override
    public Optional<DataTree> read(String name) {
        return trees.read(item.getPersistentDataContainer(), name);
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
        if (!item.editPersistentDataContainer(change)) {
            throw new IllegalStateException("Can't store data on " + describe());
        }
    }
}
