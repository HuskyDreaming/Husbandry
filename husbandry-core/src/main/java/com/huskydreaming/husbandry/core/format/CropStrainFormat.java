package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import lombok.experimental.UtilityClass;

/**
 * The layout of a crop strain, stored under {@value #NAME} on seed items and planted crops:
 * <pre>{@code
 * { version: 1, crop: "wheat", genome: { yield: [4, 4], growth: [2, 3] } }
 * }</pre>
 */
@UtilityClass
public class CropStrainFormat {

    public static final String NAME = "strain";

    /** Bump this when the layout changes, and teach {@link #read} to upgrade the old layout. */
    public static final int VERSION = 1;

    private static final String CROP = "crop";
    private static final String GENOME = "genome";

    public static DataTree write(CropStrain strain) {
        return DataTree.builder()
                .putInt(FormatVersion.KEY, VERSION)
                .putString(CROP, strain.crop())
                .putTree(GENOME, GenomeFormat.write(strain.genome()))
                .build();
    }

    public static CropStrain read(DataTree tree) {
        FormatVersion.require(tree, VERSION);
        return new CropStrain(tree.getString(CROP), GenomeFormat.read(tree.getTree(GENOME)));
    }
}
