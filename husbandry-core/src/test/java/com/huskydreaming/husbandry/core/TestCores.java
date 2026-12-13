package com.huskydreaming.husbandry.core;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.core.genetics.GeneticsRules;
import com.huskydreaming.husbandry.core.repository.sql.Database;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.SplittableRandom;
import java.util.concurrent.ForkJoinPool;
import org.slf4j.helpers.NOPLogger;

/**
 * Builds cores for tests: an in-memory database, a stopped clock and seeded randomness, so every run is the same.
 * Background work runs on the JDK's shared pool, standing in for a server's scheduler.
 */
public final class TestCores {

    /** Always {@link Samples#BORN}. */
    public static final Clock CLOCK = Clock.fixed(Samples.BORN, ZoneOffset.UTC);

    /** No chance involved, except which copy of each gene a parent passes on. */
    public static final GeneticsRules NO_CHANCE = new GeneticsRules(0, 0, 0, 0);

    private TestCores() {
    }

    public static CoreSettings settings() {
        return CoreSettings.DEFAULT.withClock(CLOCK).withRandom(new SplittableRandom(42));
    }

    public static HusbandryCore inMemory() {
        return inMemory(settings());
    }

    public static HusbandryCore inMemory(CoreSettings settings) {
        return new HusbandryCore(NOPLogger.NOP_LOGGER, ForkJoinPool.commonPool(), Database.inMemory(), settings);
    }
}
