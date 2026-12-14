package com.huskydreaming.husbandry.core.service.effect;

import java.util.List;
import lombok.With;

/**
 * What each star grade does in the world. Every list has one entry per grade, 1 star first. At 3 stars an animal
 * behaves as it does in vanilla.
 *
 * @param sizes             how big it grows, as a multiple of its normal size. 110% is the largest a cow, sheep or
 *                          pig can be and still walk through a 1-block gap.
 * @param extraProduce      how much more wool or meat it drops than vanilla, never less than 1 if it drops any
 * @param eggTimes          the time between a chicken's eggs, as a multiple of vanilla's
 * @param breedingCooldowns the wait before it can breed again, as a multiple of vanilla's 5 minutes
 * @param dryMilkChances    how often milking it gives nothing
 * @param extraMilkChances  how often milking it also fills a second empty bucket the player carries
 */
@With
public record EffectRules(
        List<Double> sizes,
        List<Integer> extraProduce,
        List<Double> eggTimes,
        List<Double> breedingCooldowns,
        List<Double> dryMilkChances,
        List<Double> extraMilkChances) {

    /** A 5 star animal is clearly better, roughly twice as good as a 1 star one, without breaking farms. */
    public static final EffectRules DEFAULT = new EffectRules(
            List.of(0.85, 0.925, 1.0, 1.05, 1.1),
            List.of(-2, -1, 0, 1, 2),
            List.of(1.5, 1.25, 1.0, 0.8, 0.6),
            List.of(2.0, 1.5, 1.0, 0.75, 0.5),
            List.of(0.5, 0.25, 0.0, 0.0, 0.0),
            List.of(0.0, 0.0, 0.0, 0.25, 0.5));

    public EffectRules {
        sizes = PerGrade.positive(sizes, "sizes");
        extraProduce = PerGrade.require(extraProduce, "extraProduce");
        eggTimes = PerGrade.positive(eggTimes, "eggTimes");
        breedingCooldowns = PerGrade.positive(breedingCooldowns, "breedingCooldowns");
        dryMilkChances = PerGrade.chances(dryMilkChances, "dryMilkChances");
        extraMilkChances = PerGrade.chances(extraMilkChances, "extraMilkChances");
    }

    public double size(int grade) {
        return PerGrade.get(sizes, grade);
    }

    public int extraProduce(int grade) {
        return PerGrade.get(extraProduce, grade);
    }

    public double eggTime(int grade) {
        return PerGrade.get(eggTimes, grade);
    }

    public double breedingCooldown(int grade) {
        return PerGrade.get(breedingCooldowns, grade);
    }

    public double dryMilkChance(int grade) {
        return PerGrade.get(dryMilkChances, grade);
    }

    public double extraMilkChance(int grade) {
        return PerGrade.get(extraMilkChances, grade);
    }
}
