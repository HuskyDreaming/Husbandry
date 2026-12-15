package com.huskydreaming.husbandry.core.service.mood;

import com.huskydreaming.husbandry.api.model.mood.Feeling;
import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.rule.RuleChecks;
import com.huskydreaming.husbandry.core.service.effect.PerGrade;
import java.time.Duration;
import java.util.List;
import lombok.With;

/**
 * How animals' moods change, and what each mood does. A mood runs from {@value Mood#MIN_LEVEL} to
 * {@value Mood#MAX_LEVEL}, and every animal starts out calm, in the middle. Every check, an animal's mood moves toward
 * the level its surroundings call for: calm, plus what it likes about them, less what crowds it. What players do to it
 * changes its mood at once. The lists have one value for each feeling, miserable first.
 *
 * @param checkInterval         how often each animal looks around itself
 * @param changePerCheck        how far its mood moves toward what its surroundings call for, each check. From 1 to
 *                              the whole range of a mood.
 * @param homeGround            how much standing on the ground its kind lives on in the wild adds: grass, or for goats
 *                              stone and snow too, and for rabbits sand and snow
 * @param openSky               how much open sky above it adds
 * @param crowdingRadius        how near, in blocks, other animals have to be to crowd it. From 1 to
 *                              {@value #MAX_CROWDING_RADIUS}.
 * @param comfortableNeighbours how many other animals can be that near before it feels crowded
 * @param crowding              how much each other animal beyond those takes away
 * @param fedByHand             how much being fed by hand, as when it is fed to breed, raises its mood
 * @param hurt                  how much being hurt lowers its mood
 * @param yields                for each feeling, how much wool, meat, eggs and milk it gives, as a multiple of what its
 *                              stars say
 * @param breedingChances       for each feeling, how often it goes into love mode when it is fed
 */
@With
public record MoodRules(
        Duration checkInterval,
        int changePerCheck,
        int homeGround,
        int openSky,
        int crowdingRadius,
        int comfortableNeighbours,
        int crowding,
        int fedByHand,
        int hurt,
        List<Double> yields,
        List<Double> breedingChances) {

    /** The farthest other animals can crowd one from, so each check searches only a small space. */
    public static final int MAX_CROWDING_RADIUS = 16;
    private static final int SMALLEST_CHANGE = 1;
    private static final int NEAREST_RADIUS = 1;

    /**
     * An animal alone on grass under open sky becomes happy in about 6 minutes. In a barn with no grass or sky and a
     * dozen others within 3 blocks it sinks to miserable in about 8, and has to be fed by hand twice before it breeds.
     * Mood changes what an animal gives by a quarter at most, less than its stars do.
     */
    public static final MoodRules DEFAULT = new MoodRules(
            Duration.ofMinutes(1), 5,
            15, 15,
            3, 4, 5,
            10, 15,
            List.of(0.75, 0.9, 1.0, 1.1, 1.25),
            List.of(0.0, 1.0, 1.0, 1.0, 1.0));

    public MoodRules {
        RuleChecks.longerThanZero(checkInterval, "checkInterval");
        RuleChecks.between(changePerCheck, SMALLEST_CHANGE, Mood.MAX_LEVEL - Mood.MIN_LEVEL, "changePerCheck");
        RuleChecks.notNegative(homeGround, "homeGround");
        RuleChecks.notNegative(openSky, "openSky");
        RuleChecks.between(crowdingRadius, NEAREST_RADIUS, MAX_CROWDING_RADIUS, "crowdingRadius");
        RuleChecks.notNegative(comfortableNeighbours, "comfortableNeighbours");
        RuleChecks.notNegative(crowding, "crowding");
        RuleChecks.notNegative(fedByHand, "fedByHand");
        RuleChecks.notNegative(hurt, "hurt");
        yields = PerGrade.positive(yields, "yields");
        breedingChances = PerGrade.chances(breedingChances, "breedingChances");
    }

    public double yield(Feeling feeling) {
        return PerGrade.get(yields, feeling.grade());
    }

    public double breedingChance(Feeling feeling) {
        return PerGrade.get(breedingChances, feeling.grade());
    }
}
