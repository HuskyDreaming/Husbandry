package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import lombok.experimental.UtilityClass;

/**
 * The layout of a block of farmland's soil, stored under {@value #NAME}:
 * <pre>{@code
 * { version: 2, fertility: 60, last_crop: "wheat", updated_at: 1830000 }
 * }</pre>
 * {@code last_crop} is left out until something has been harvested, and {@code updated_at} is a game time in ticks.
 * Version 1, a chunk's soil with no time, was never written by any release, so there is nothing older to upgrade.
 */
@UtilityClass
public class SoilFormat {

    public static final String NAME = "soil";

    /** Bump this when the layout changes, and teach {@link #read} to upgrade the old layout. */
    public static final int VERSION = 2;

    private static final String FERTILITY = "fertility";
    private static final String LAST_CROP = "last_crop";
    private static final String UPDATED_AT = "updated_at";

    public static DataTree write(SoilPatch soil) {
        var tree = DataTree.builder()
                .putInt(FormatVersion.KEY, VERSION)
                .putInt(FERTILITY, soil.fertility())
                .putLong(UPDATED_AT, soil.updatedAt());
        soil.findLastCrop().ifPresent(crop -> tree.putString(LAST_CROP, crop));
        return tree.build();
    }

    public static SoilPatch read(DataTree tree) {
        FormatVersion.require(tree, VERSION);
        return new SoilPatch(tree.getInt(FERTILITY), tree.findString(LAST_CROP).orElse(null), tree.getLong(UPDATED_AT));
    }
}
