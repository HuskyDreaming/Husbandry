package com.huskydreaming.husbandry.core.service.effect;

import com.huskydreaming.husbandry.core.rule.RuleChecks;
import java.time.Duration;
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
        RuleChecks.chance(goldenFleeceChance, "goldenFleeceChance");
        RuleChecks.atLeastOne(goldNuggets, "goldNuggets");
        RuleChecks.chance(doubleYolkChance, "doubleYolkChance");
        RuleChecks.chance(hatchChance, "hatchChance");
        RuleChecks.atLeastOne(chicks, "chicks");
        RuleChecks.chance(luckyFootChance, "luckyFootChance");
        RuleChecks.longerThanZero(digInterval, "digInterval");
        RuleChecks.chance(digChance, "digChance");
        RuleChecks.chance(treasureChance, "treasureChance");
        RuleChecks.longerThanZero(hornRegrowth, "hornRegrowth");
        RuleChecks.atLeastOne(richMilkNutrition, "richMilkNutrition");
        RuleChecks.notNegative(richMilkSaturation, "richMilkSaturation");
    }
}
