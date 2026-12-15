package com.huskydreaming.husbandry.core.service.effect;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.service.mood.MoodService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.util.Optional;
import java.util.random.RandomGenerator;
import lombok.RequiredArgsConstructor;

/**
 * What an animal's star grades do in the world: its size, its wool, meat, eggs and milk, and how soon it can breed
 * again. Its mood changes its wool, meat, eggs and milk too, on top of its stars. Only females give milk or lay eggs. An
 * animal Husbandry doesn't keep behaves as in vanilla. Reading an animal here never starts tracking it.
 */
@RequiredArgsConstructor
public final class EffectService {

    /** A yield of exactly what the stars say, as a multiple of it. */
    private static final double WHOLE = 1.0;

    private final LivestockService livestock;
    private final MoodService moods;
    private final EffectRules rules;
    private final RandomGenerator random;

    /** How big it grows, as a multiple of its normal size. */
    public double size(AnimalHolder animal) {
        return grade(animal, Trait.SIZE).map(rules::size).orElse(1.0);
    }

    /** How big an animal with these genes grows, for when its data has just been read anyway. */
    public double size(Livestock animal) {
        return grade(animal, Trait.SIZE).map(rules::size).orElse(1.0);
    }

    /** Whether it can give milk or lay eggs at all: only females can. An animal Husbandry doesn't track can. */
    public boolean givesMilkOrEggs(AnimalHolder animal) {
        if (!livestock.keeps(animal)) {
            return true;
        }
        return livestock.find(animal).map(this::givesMilkOrEggs).orElse(true);
    }

    /** Whether an animal with these genes can give milk or lay eggs: whether it is female. */
    public boolean givesMilkOrEggs(Livestock animal) {
        return animal.sex() == Sex.FEMALE;
    }

    /**
     * How much wool or meat it gives, where vanilla would give this much: what its stars add or take away, then as much
     * more or less as its mood says, rounded at random so that it averages out. It never drops to nothing when vanilla
     * gives some, and gives nothing when vanilla gives nothing.
     */
    public int produce(AnimalHolder animal, int vanillaCount) {
        if (vanillaCount <= 0 || !livestock.keeps(animal)) {
            return vanillaCount;
        }
        int byStars = grade(animal, Trait.YIELD)
                .map(grade -> Math.max(1, vanillaCount + rules.extraProduce(grade)))
                .orElse(vanillaCount);
        return Math.max(1, randomRound(byStars * moods.yield(animal)));
    }

    /**
     * How many ticks until a chicken lays its next egg, where vanilla would wait this long. A hen whose mood has her
     * give more lays sooner.
     */
    public int eggTime(AnimalHolder chicken, int vanillaTicks) {
        if (!livestock.keeps(chicken)) {
            return vanillaTicks;
        }
        double byStars = grade(chicken, Trait.YIELD).map(rules::eggTime).orElse(WHOLE);
        return scale(vanillaTicks, byStars / moods.yield(chicken));
    }

    /**
     * How many eggs a chicken lays, where vanilla lays this many at vanilla's times, for a server that can't change
     * when chickens lay. A hen that lays faster sometimes lays more at once, and one that lays slower sometimes lays
     * none, so on average she lays as many as {@link #eggTime} says she would.
     */
    public int eggsAtVanillaTimes(AnimalHolder chicken, int vanillaEggs) {
        if (!livestock.keeps(chicken)) {
            return vanillaEggs;
        }
        double byStars = grade(chicken, Trait.YIELD).map(grade -> WHOLE / rules.eggTime(grade)).orElse(WHOLE);
        return randomRound(vanillaEggs * byStars * moods.yield(chicken));
    }

    /** How many ticks until it can breed again, where vanilla would wait this long. */
    public int breedingCooldown(AnimalHolder animal, int vanillaTicks) {
        return grade(animal, Trait.FERTILITY)
                .map(grade -> scale(vanillaTicks, rules.breedingCooldown(grade)))
                .orElse(vanillaTicks);
    }

    /**
     * Rolls whether milking it gives nothing this time: as often as its stars say, and as much more often as its mood
     * has it give less.
     */
    public boolean milkRunsDry(AnimalHolder animal) {
        if (!livestock.keeps(animal)) {
            return false;
        }
        boolean byStars = grade(animal, Trait.YIELD).map(grade -> roll(rules.dryMilkChance(grade))).orElse(false);
        return byStars || roll(WHOLE - moods.yield(animal));
    }

    /**
     * Rolls whether milking it also fills a second empty bucket this time: as often as its stars say, and as much more
     * often as its mood has it give more.
     */
    public boolean givesExtraMilk(AnimalHolder animal) {
        if (!livestock.keeps(animal)) {
            return false;
        }
        boolean byStars = grade(animal, Trait.YIELD).map(grade -> roll(rules.extraMilkChance(grade))).orElse(false);
        return byStars || roll(moods.yield(animal) - WHOLE);
    }

    /** The trait's grade, or empty if Husbandry doesn't track the animal or it doesn't have the trait. */
    private Optional<Integer> grade(AnimalHolder animal, Trait trait) {
        if (!livestock.keeps(animal)) {
            return Optional.empty();
        }
        return livestock.find(animal).flatMap(tracked -> grade(tracked, trait));
    }

    private static Optional<Integer> grade(Livestock animal, Trait trait) {
        return animal.genome().gene(trait).map(GenePair::grade);
    }

    private boolean roll(double chance) {
        return chance > 0 && random.nextDouble() < chance;
    }

    /** The whole part, and one more as often as the fraction says, so the average is the amount. */
    private int randomRound(double amount) {
        int whole = (int) Math.floor(amount);
        return whole + (roll(amount - whole) ? 1 : 0);
    }

    private static int scale(int ticks, double factor) {
        return Math.max(1, (int) Math.round(ticks * factor));
    }
}
