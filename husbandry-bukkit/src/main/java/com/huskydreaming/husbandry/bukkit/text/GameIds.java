package com.huskydreaming.husbandry.bukkit.text;

import lombok.experimental.UtilityClass;
import org.bukkit.Keyed;

/** The game's ids for its blocks, items and entities, which name them in its language files and Husbandry's data. */
@UtilityClass
public class GameIds {

    /**
     * Its id without the namespace, such as {@code wheat}. Spigot deprecates Material's own {@code getKey()} for
     * {@code getKeyOrThrow()}, which Paper hasn't got, so this goes through {@link Keyed}, which both have.
     */
    public static String of(Keyed thing) {
        return thing.getKey().getKey();
    }
}
