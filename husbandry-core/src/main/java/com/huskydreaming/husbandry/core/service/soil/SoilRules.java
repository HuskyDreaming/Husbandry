package com.huskydreaming.husbandry.core.service.soil;

import com.huskydreaming.husbandry.core.service.effect.PerGrade;
import java.util.List;
import lombok.With;

/**
 * How soil wears out and recovers, and what its star grades do. Fertility runs from 0 to 100.
 *
 * @param sameCropWear   how much fertility a harvest takes when the crop is the same as the last one harvested there
 * @param otherCropWear  how much a harvest takes when the crop is a different one, or the first: rotating crops spares
 *                       the soil
 * @param recoveryPerDay how much fertility soil regains each Minecraft day, with or without a crop growing in it. From
 *                       1 to {@value #TICKS_PER_DAY}.
 * @param boneMeal       how much one bone meal on bare farmland adds
 * @param harvests       for each soil grade, 1 star first, how much of a ripe crop's harvest it gives, as a share of
 *                       what the crop would give in fresh soil
 */
@With
public record SoilRules(int sameCropWear, int otherCropWear, int recoveryPerDay, int boneMeal, List<Double> harvests) {

    /** A Minecraft day: 20 minutes at 20 ticks a second. */
    public static final long TICKS_PER_DAY = 24_000;

    /**
     * A field planted solid with one crop ripens about every 2.4 days, so growing that crop over and over wears its
     * soil from rich to poor in about 8 hours of play, and sooner in a field laid out to grow faster or fed bone meal.
     * Crops that take turns keep soil rich, and resting worn soil restores it in about 5 hours.
     */
    public static final SoilRules DEFAULT = new SoilRules(20, 4, 5, 10, List.of(0.5, 0.65, 0.8, 0.9, 1.0));

    public SoilRules {
        requireNotNegative(sameCropWear, "sameCropWear");
        requireNotNegative(otherCropWear, "otherCropWear");
        requireNotNegative(boneMeal, "boneMeal");
        if (recoveryPerDay < 1 || recoveryPerDay > TICKS_PER_DAY) {
            throw new IllegalArgumentException(
                    "recoveryPerDay must be from 1 to " + TICKS_PER_DAY + ", but was " + recoveryPerDay);
        }
        harvests = PerGrade.positive(harvests, "harvests");
    }

    /** How long soil takes to regain one point of fertility. */
    public long ticksPerPoint() {
        return TICKS_PER_DAY / recoveryPerDay;
    }

    public double harvest(int grade) {
        return PerGrade.get(harvests, grade);
    }

    private static void requireNotNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be below 0, but was " + value);
        }
    }
}
