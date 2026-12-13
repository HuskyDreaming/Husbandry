package com.huskydreaming.husbandry.core.storage.holder;

import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.Optional;

/**
 * Something in the game that can carry Husbandry's data: an animal, a chunk, a planted crop or a seed item. Each
 * platform wraps its own objects in data holders, and stores the trees however that platform keeps data.
 */
public interface DataHolder {

    /**
     * The tree stored under this name, or empty if nothing is.
     *
     * @throws CorruptDataException if something is stored under the name but it isn't a tree Husbandry can read
     */
    Optional<DataTree> read(String name);

    /** Stores the tree under this name, replacing whatever was there. */
    void write(String name, DataTree tree);

    void remove(String name);

    /** A short description for log messages, such as {@code SHEEP 7f3c0a1e-...}. */
    String describe();
}
