package com.huskydreaming.husbandry.core.service.mood;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.repository.MoodRepository;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.time.Duration;
import java.util.random.RandomGenerator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Looks after the moods of the animals Husbandry keeps. Room to roam on the ground its kind likes, under open sky,
 * makes an animal happier, and crowding makes it unhappy. Being fed by hand cheers it up, and being hurt upsets it.
 * A happy animal gives more, and a miserable one gives less and won't breed.
 *
 * <p>An animal whose species Husbandry doesn't keep is always calm and gives as in vanilla. Call it on the thread that
 * owns the animal.
 */
@RequiredArgsConstructor
public final class MoodService {

    private final LivestockService livestock;
    private final MoodRepository moods;
    @Getter
    private final MoodRules rules;
    private final RandomGenerator random;

    /** The animal's mood now. */
    public Mood find(AnimalHolder animal) {
        return livestock.keeps(animal) ? moods.find(animal) : Mood.CALM;
    }

    /**
     * The level these surroundings call for: calm, raised by what the animal likes about them and lowered by each
     * neighbour more than it is comfortable with.
     */
    public int target(Surroundings around) {
        long crowd = Math.max(0, around.neighbours() - rules.comfortableNeighbours());
        long level = Mood.CALM.level()
                + (around.homeGround() ? rules.homeGround() : 0)
                + (around.openSky() ? rules.openSky() : 0)
                - crowd * rules.crowding();
        return Math.clamp(level, Mood.MIN_LEVEL, Mood.MAX_LEVEL);
    }

    /**
     * One of the animal's checks: its mood moves toward what its surroundings call for, by at most
     * {@link MoodRules#changePerCheck()}.
     *
     * @return its mood now
     */
    public Mood settle(AnimalHolder animal, Surroundings around) {
        if (!livestock.keeps(animal)) {
            return Mood.CALM;
        }
        var mood = moods.find(animal);
        int step = Math.clamp(target(around) - mood.level(), -rules.changePerCheck(), rules.changePerCheck());
        return change(animal, mood, step);
    }

    /** The animal was fed by hand, as when a player feeds it to breed, which cheers it up. */
    public void fedByHand(AnimalHolder animal) {
        if (livestock.keeps(animal)) {
            change(animal, moods.find(animal), rules.fedByHand());
        }
    }

    /** The animal was hurt, which upsets it. */
    public void hurt(AnimalHolder animal) {
        if (livestock.keeps(animal)) {
            change(animal, moods.find(animal), -rules.hurt());
        }
    }

    /** Rolls whether the animal goes into love mode now, as often as its mood lets it. */
    public boolean willBreed(AnimalHolder animal) {
        return roll(rules.breedingChance(find(animal).feeling()));
    }

    /** How much wool, meat, eggs and milk it gives, as a multiple of what its stars say. */
    public double yield(AnimalHolder animal) {
        return rules.yield(find(animal).feeling());
    }

    /**
     * When an animal's first check comes: a random time no longer than {@link MoodRules#checkInterval()}, so animals
     * that appear together, as when their chunk loads, don't all look around on the same tick.
     */
    public Duration firstCheck() {
        return Duration.ofNanos(random.nextLong(1, rules.checkInterval().toNanos() + 1));
    }

    private Mood change(AnimalHolder animal, Mood mood, int change) {
        var changed = mood.plus(change);
        if (!changed.equals(mood)) {
            moods.save(animal, changed);
        }
        return changed;
    }

    private boolean roll(double chance) {
        return chance > 0 && random.nextDouble() < chance;
    }
}
