package com.huskydreaming.husbandry.core.service.effect;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.core.rule.InvalidRuleException;
import com.huskydreaming.husbandry.core.rule.RuleChecks;
import java.util.List;
import lombok.experimental.UtilityClass;

/** Checks and reads the lists in the rules that have one value for each star grade, 1 star first. */
@UtilityClass
public class PerGrade {

    /** How many values each list has. */
    public static final int GRADES = GenePair.MAX_GRADE - GenePair.MIN_GRADE + 1;

    /** The value for this grade. */
    public static <T> T get(List<T> values, int grade) {
        if (grade < GenePair.MIN_GRADE || grade > GenePair.MAX_GRADE) {
            throw new IllegalArgumentException("A grade is from " + GenePair.MIN_GRADE + " to " + GenePair.MAX_GRADE
                    + ", not " + grade);
        }
        return values.get(grade - GenePair.MIN_GRADE);
    }

    /** A copy of the values, after checking there is one for each grade. */
    public static <T> List<T> require(List<T> values, String name) {
        var copy = List.copyOf(values);
        if (copy.size() != GRADES) {
            throw new InvalidRuleException(name, "needs one value for each of the " + GRADES + " grades, but has "
                    + copy.size());
        }
        return copy;
    }

    /** As {@link #require}, also checking every value is above 0. */
    public static List<Double> positive(List<Double> values, String name) {
        var copy = require(values, name);
        if (copy.stream().anyMatch(value -> !(value > 0))) {
            throw new InvalidRuleException(name, "must all be above 0, but were " + copy);
        }
        return copy;
    }

    /** As {@link #require}, also checking every value is a chance from 0 to 1. */
    public static List<Double> chances(List<Double> values, String name) {
        var copy = require(values, name);
        if (!copy.stream().allMatch(RuleChecks::isChance)) {
            throw new InvalidRuleException(name, "must all be chances from 0 to 1, but were " + copy);
        }
        return copy;
    }
}
