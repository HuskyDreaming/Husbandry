package com.huskydreaming.husbandry.core.service.effect;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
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

    /** One entry for each grade. Declared before {@link #DEFAULT}, which is checked against it. */
    private static final int GRADES = GenePair.MAX_GRADE - GenePair.MIN_GRADE + 1;

    /** A 5 star animal is clearly better, roughly twice as good as a 1 star one, without breaking farms. */
    public static final EffectRules DEFAULT = new EffectRules(
            List.of(0.85, 0.925, 1.0, 1.05, 1.1),
            List.of(-2, -1, 0, 1, 2),
            List.of(1.5, 1.25, 1.0, 0.8, 0.6),
            List.of(2.0, 1.5, 1.0, 0.75, 0.5),
            List.of(0.5, 0.25, 0.0, 0.0, 0.0),
            List.of(0.0, 0.0, 0.0, 0.25, 0.5));

    public EffectRules {
        sizes = positive(sizes, "sizes");
        extraProduce = perGrade(extraProduce, "extraProduce");
        eggTimes = positive(eggTimes, "eggTimes");
        breedingCooldowns = positive(breedingCooldowns, "breedingCooldowns");
        dryMilkChances = chances(dryMilkChances, "dryMilkChances");
        extraMilkChances = chances(extraMilkChances, "extraMilkChances");
    }

    public double size(int grade) {
        return sizes.get(index(grade));
    }

    public int extraProduce(int grade) {
        return extraProduce.get(index(grade));
    }

    public double eggTime(int grade) {
        return eggTimes.get(index(grade));
    }

    public double breedingCooldown(int grade) {
        return breedingCooldowns.get(index(grade));
    }

    public double dryMilkChance(int grade) {
        return dryMilkChances.get(index(grade));
    }

    public double extraMilkChance(int grade) {
        return extraMilkChances.get(index(grade));
    }

    private static int index(int grade) {
        if (grade < GenePair.MIN_GRADE || grade > GenePair.MAX_GRADE) {
            throw new IllegalArgumentException("A grade is from " + GenePair.MIN_GRADE + " to " + GenePair.MAX_GRADE
                    + ", not " + grade);
        }
        return grade - GenePair.MIN_GRADE;
    }

    private static <T> List<T> perGrade(List<T> values, String name) {
        var copy = List.copyOf(values);
        if (copy.size() != GRADES) {
            throw new IllegalArgumentException(name + " needs one value for each of the " + GRADES + " grades, but has "
                    + copy.size());
        }
        return copy;
    }

    private static List<Double> positive(List<Double> values, String name) {
        var copy = perGrade(values, name);
        if (copy.stream().anyMatch(value -> !(value > 0))) {
            throw new IllegalArgumentException(name + " must all be above 0, but were " + copy);
        }
        return copy;
    }

    private static List<Double> chances(List<Double> values, String name) {
        var copy = perGrade(values, name);
        if (copy.stream().anyMatch(chance -> !(chance >= 0 && chance <= 1))) {
            throw new IllegalArgumentException(name + " must all be from 0 to 1, but were " + copy);
        }
        return copy;
    }
}
