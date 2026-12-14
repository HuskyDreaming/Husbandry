package com.huskydreaming.husbandry.core.rule;

import java.time.Duration;
import java.util.Objects;
import lombok.experimental.UtilityClass;

/** Checks the values of rules, throwing an {@link InvalidRuleException} that names the rule when one can't work. */
@UtilityClass
public class RuleChecks {

    /** A chance runs from never to always. */
    private static final int NEVER = 0;
    private static final int ALWAYS = 1;
    /** The least that amounts, such as wear, can be. */
    private static final int NONE = 0;
    /** The fewest there can be of something there must be some of. */
    private static final int ONE = 1;

    /** Whether the value is a chance, from 0 (never) to 1 (always). */
    public static boolean isChance(double value) {
        return value >= NEVER && value <= ALWAYS;
    }

    /** Checks the value is a chance, from 0 (never) to 1 (always). */
    public static void chance(double value, String rule) {
        if (!isChance(value)) {
            throw new InvalidRuleException(rule, "must be from " + NEVER + " to " + ALWAYS + ", but was " + value);
        }
    }

    /** Checks the amount isn't below 0. */
    public static void notNegative(double amount, String rule) {
        if (!(amount >= NONE)) {
            throw new InvalidRuleException(rule, "can't be below " + NONE + ", but was " + amount);
        }
    }

    /** Checks the amount isn't below 0. */
    public static void notNegative(long amount, String rule) {
        if (amount < NONE) {
            throw new InvalidRuleException(rule, "can't be below " + NONE + ", but was " + amount);
        }
    }

    /** Checks there is at least one. */
    public static void atLeastOne(long count, String rule) {
        if (count < ONE) {
            throw new InvalidRuleException(rule, "must be at least " + ONE + ", but was " + count);
        }
    }

    /** Checks the amount is from the least to the most it can be. */
    public static void between(long amount, long least, long most, String rule) {
        if (amount < least || amount > most) {
            throw new InvalidRuleException(rule, "must be from " + least + " to " + most + ", but was " + amount);
        }
    }

    /** Checks the time is longer than none. */
    public static void longerThanZero(Duration duration, String rule) {
        Objects.requireNonNull(duration, rule);
        if (duration.isNegative() || duration.isZero()) {
            throw new InvalidRuleException(rule, "must be longer than " + NONE);
        }
    }
}
