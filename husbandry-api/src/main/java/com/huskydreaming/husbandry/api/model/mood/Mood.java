package com.huskydreaming.husbandry.api.model.mood;

/**
 * How an animal feels about where it lives and how it is treated. Unlike its genes, its mood changes all the time and
 * is never passed on. It is stored on the animal.
 *
 * @param level from {@value #MIN_LEVEL} (as miserable as it gets) to {@value #MAX_LEVEL} (as happy as it gets)
 */
public record Mood(int level) {

    public static final int MIN_LEVEL = 0;
    public static final int MAX_LEVEL = 100;

    /** Each feeling covers this many levels: miserable is 0 to 19, and happy 80 to 100. */
    private static final int LEVELS_PER_FEELING = (MAX_LEVEL - MIN_LEVEL) / Feeling.values().length;

    /** How every animal starts out, in the middle: neither happy nor unhappy. */
    public static final Mood CALM = new Mood((MIN_LEVEL + MAX_LEVEL) / 2);

    public Mood {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException(
                    "A mood's level must be from " + MIN_LEVEL + " to " + MAX_LEVEL + ", but was " + level);
        }
    }

    /** The word for this mood. */
    public Feeling feeling() {
        var feelings = Feeling.values();
        return feelings[Math.min(feelings.length - 1, (level - MIN_LEVEL) / LEVELS_PER_FEELING)];
    }

    /** This mood raised by this much, or lowered for a change below 0, but never past the lowest or highest level. */
    public Mood plus(int change) {
        return new Mood(Math.clamp((long) level + change, MIN_LEVEL, MAX_LEVEL));
    }

    /** Whether the animal is as it started out, so there is nothing to remember. */
    public boolean calm() {
        return level == CALM.level;
    }
}
