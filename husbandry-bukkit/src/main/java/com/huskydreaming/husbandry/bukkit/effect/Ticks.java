package com.huskydreaming.husbandry.bukkit.effect;

import java.time.Duration;
import lombok.experimental.UtilityClass;

/** Converts times to the game's ticks. */
@UtilityClass
public class Ticks {

    /** The game runs 20 ticks a second. */
    public static final long PER_SECOND = 20;
    private static final long MILLIS_PER_SECOND = Duration.ofSeconds(1).toMillis();

    /** How many ticks this takes, at least 1. */
    public static long of(Duration duration) {
        return Math.max(1, duration.toMillis() * PER_SECOND / MILLIS_PER_SECOND);
    }
}
