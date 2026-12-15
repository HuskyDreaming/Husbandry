package com.huskydreaming.husbandry.api.model.mood;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import java.util.Locale;

/** The word for an animal's {@link Mood}, from the worst to the best. Every animal starts out calm. */
public enum Feeling {

    MISERABLE,
    UNHAPPY,
    CALM,
    CONTENT,
    HAPPY;

    /** The feeling's id in the language files, such as {@code content}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Where the feeling stands, from {@value GenePair#MIN_GRADE} for miserable to {@value GenePair#MAX_GRADE} for
     * happy, so that rules can have one value for each feeling as they have for each star grade.
     */
    public int grade() {
        return ordinal() + GenePair.MIN_GRADE;
    }
}
