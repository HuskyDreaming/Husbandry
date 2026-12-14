package com.huskydreaming.husbandry.bukkit.server;

import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import org.bukkit.entity.Chicken;

/**
 * When chickens lay. Paper can set a chicken's egg timer; Spigot can't, so there a hen lays at vanilla's times and her
 * Yield changes how many eggs she lays instead, to the same number over time.
 */
public interface EggTimer {

    /** Stops a rooster ever trying to lay, where the server can. Elsewhere its eggs are called off as it lays them. */
    void stop(Chicken rooster);

    /**
     * A hen is laying this many eggs. Sets when she lays her next, or where the server can't, changes how many she lays
     * now.
     *
     * @return how many eggs she lays, which may be none
     */
    int laid(Chicken hen, AnimalHolder animal, int eggs);
}
