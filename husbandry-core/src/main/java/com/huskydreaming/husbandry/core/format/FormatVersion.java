package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import lombok.experimental.UtilityClass;

/** Checks the {@code version} every top-level format records. */
@UtilityClass
class FormatVersion {

    static final String KEY = "version";

    /**
     * The version the tree was stored in, which must be one this version of Husbandry reads.
     *
     * @throws CorruptDataException if it is older than {@code oldest} or newer than {@code newest}
     */
    static int read(DataTree tree, int oldest, int newest) {
        int version = tree.getInt(KEY);
        if (version < oldest || version > newest) {
            throw new CorruptDataException("Stored in format version " + version
                    + ", but this version of Husbandry reads versions " + oldest + " to " + newest);
        }
        return version;
    }

    static void require(DataTree tree, int supported) {
        int version = tree.getInt(KEY);
        if (version != supported) {
            throw new CorruptDataException(
                    "Stored in format version " + version + ", but this version of Husbandry reads version " + supported);
        }
    }
}
