package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import lombok.experimental.UtilityClass;

/**
 * The layout of a chunk's soil, stored on the chunk under {@value #NAME}:
 * <pre>{@code
 * { version: 1, fertility: 60, last_crop: "wheat" }
 * }</pre>
 * {@code last_crop} is left out until something has been harvested.
 */
@UtilityClass
public class SoilFormat {

    public static final String NAME = "soil";

    /** Bump this when the layout changes, and teach {@link #read} to upgrade the old layout. */
    public static final int VERSION = 1;

    private static final String FERTILITY = "fertility";
    private static final String LAST_CROP = "last_crop";

    public static DataTree write(SoilPatch soil) {
        var tree = DataTree.builder()
                .putInt(FormatVersion.KEY, VERSION)
                .putInt(FERTILITY, soil.fertility());
        soil.findLastCrop().ifPresent(crop -> tree.putString(LAST_CROP, crop));
        return tree.build();
    }

    public static SoilPatch read(DataTree tree) {
        FormatVersion.require(tree, VERSION);
        return new SoilPatch(tree.getInt(FERTILITY), tree.findString(LAST_CROP).orElse(null));
    }
}
