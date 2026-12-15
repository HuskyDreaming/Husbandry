package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import lombok.experimental.UtilityClass;

/**
 * The layout of an animal's mood, stored on the animal under {@value #NAME}, apart from its genes as it changes all the
 * time:
 * <pre>{@code
 * { version: 1, level: 63 }
 * }</pre>
 */
@UtilityClass
public class MoodFormat {

    public static final String NAME = "mood";

    /** Bump this when the layout changes, and teach {@link #read} to upgrade the old layout. */
    public static final int VERSION = 1;

    private static final String LEVEL = "level";

    public static DataTree write(Mood mood) {
        return DataTree.builder()
                .putInt(FormatVersion.KEY, VERSION)
                .putInt(LEVEL, mood.level())
                .build();
    }

    public static Mood read(DataTree tree) {
        FormatVersion.require(tree, VERSION);
        return new Mood(tree.getInt(LEVEL));
    }
}
