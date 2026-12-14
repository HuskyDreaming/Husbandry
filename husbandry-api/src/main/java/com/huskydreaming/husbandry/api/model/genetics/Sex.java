package com.huskydreaming.husbandry.api.model.genetics;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** An animal's sex. It takes a female and a male to have young. */
public enum Sex {

    FEMALE,
    MALE;

    /** The sex's id in stored data: {@code female} or {@code male}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Finds a sex by its {@link #id()}. Empty for any other text. */
    public static Optional<Sex> fromId(String id) {
        return Arrays.stream(values()).filter(sex -> sex.id().equals(id)).findFirst();
    }
}
