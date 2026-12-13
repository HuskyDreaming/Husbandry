package com.huskydreaming.husbandry.core.storage.tree;

import java.util.Objects;

/** A tree nested inside another tree. */
public record TreeValue(DataTree tree) implements DataValue {

    public TreeValue {
        Objects.requireNonNull(tree, "tree");
    }
}
