package com.huskydreaming.husbandry.core.service.effect;

import java.time.Duration;
import java.util.Objects;
import lombok.With;

/**
 * What each rare trait does for an animal that shows it.
 *
 * @param goldenFleeceChance how often shearing a sheep with the golden fleece also gives gold nuggets
 * @param goldNuggets        the most gold nuggets it gives then. It gives at least 1.
 * @param doubleYolkChance   how often a hen with the double yolk lays two eggs at once
 * @param hatchChance        how often one of its eggs hatches when vanilla's own roll, 1 in 8, says it doesn't
 * @param chicks             the fewest chicks one of its eggs hatches, where vanilla's usually hatch 1
 * @param luckyFootChance    how often a rabbit with the lucky foot drops a rabbit's foot when a player kills it, where
 *                           vanilla's drop one 1 time in 10
 * @param digInterval        how often a pig with the truffle snout tries digging, while it stands on dirt or grass
 * @param digChance          how often it finds something when it tries
 * @param treasureChance     how often what it finds is treasure, rather than a mushroom
 * @param hornRegrowth       how often a goat with the sure foot regrows a horn it has shed
 * @param richMilkNutrition  how much hunger rich milk fills, in half drumsticks
 * @param richMilkSaturation how much saturation rich milk gives
 */
@With
public record RareTraitRules(
        double goldenFleeceChance,
        int goldNuggets,
        double doubleYolkChance,
        double hatchChance,
        int chicks,
        double luckyFootChance,
        Duration digInterval,
        double digChance,
        double treasureChance,
        Duration hornRegrowth,
        int richMilkNutrition,
        float richMilkSaturation) {

    /**
     * Worth the long breeding it takes to bring a rare trait out, without making a farm of them the best way to get
     * gold, emeralds or food. A pig digs something up about every 5 minutes, and 1 find in 10 is treasure. Rich milk
     * fills as much as bread.
     */
    public static final RareTraitRules DEFAULT = new RareTraitRules(
            0.5, 3,
            0.5, 0.25, 2,
            0.5,
            Duration.ofMinutes(1), 0.2, 0.1,
            Duration.ofMinutes(10),
            5, 6.0f);

    public RareTraitRules {
        chance(goldenFleeceChance, "goldenFleeceChance");
        atLeastOne(goldNuggets, "goldNuggets");
        chance(doubleYolkChance, "doubleYolkChance");
        chance(hatchChance, "hatchChance");
        atLeastOne(chicks, "chicks");
        chance(luckyFootChance, "luckyFootChance");
        positive(digInterval, "digInterval");
        chance(digChance, "digChance");
        chance(treasureChance, "treasureChance");
        positive(hornRegrowth, "hornRegrowth");
        atLeastOne(richMilkNutrition, "richMilkNutrition");
        if (!(richMilkSaturation >= 0)) {
            throw new IllegalArgumentException("richMilkSaturation can't be below 0, but was " + richMilkSaturation);
        }
    }

    private static void chance(double chance, String name) {
        if (!(chance >= 0 && chance <= 1)) {
            throw new IllegalArgumentException(name + " must be from 0 to 1, but was " + chance);
        }
    }

    private static void atLeastOne(int count, String name) {
        if (count < 1) {
            throw new IllegalArgumentException(name + " must be at least 1, but was " + count);
        }
    }

    private static void positive(Duration duration, String name) {
        Objects.requireNonNull(duration, name);
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException(name + " must be longer than 0, but was " + duration);
        }
    }
}
