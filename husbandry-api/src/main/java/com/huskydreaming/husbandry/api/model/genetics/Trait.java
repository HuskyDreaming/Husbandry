package com.huskydreaming.husbandry.api.model.genetics;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** A trait that animals or crops inherit. Players see each one as a grade from 1 to 5 stars. */
public enum Trait {

    /** How large an animal grows. */
    SIZE,

    /** How much an animal or crop produces: wool, milk, eggs or harvest. */
    YIELD,

    /** How soon an animal can breed again. */
    FERTILITY,

    /** How fast a crop grows. */
    GROWTH;

    /** The trait's id in stored data, such as {@code size}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Finds a trait by its {@link #id()}. Empty for ids this version doesn't know. */
    public static Optional<Trait> fromId(String id) {
        return Arrays.stream(values()).filter(trait -> trait.id().equals(id)).findFirst();
    }
}
