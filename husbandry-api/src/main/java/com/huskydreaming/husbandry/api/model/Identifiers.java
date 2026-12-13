package com.huskydreaming.husbandry.api.model;

import java.util.Objects;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;

/**
 * Checks the ids Husbandry uses for species, crops and rare traits, such as {@code sheep} or {@code golden_fleece}.
 * Ids may only use a-z, 0-9 and {@code _}, so every platform can store them.
 */
@UtilityClass
public class Identifiers {

    private static final Pattern VALID = Pattern.compile("[a-z0-9_]+");

    /**
     * Returns the id if it is valid.
     *
     * @param what what the id is for, used in the error message
     * @throws IllegalArgumentException if the id uses characters other than a-z, 0-9 and {@code _}
     */
    public static String require(String id, String what) {
        Objects.requireNonNull(id, what);
        if (!VALID.matcher(id).matches()) {
            throw new IllegalArgumentException(what + " may only use a-z, 0-9 and _, but was '" + id + "'");
        }
        return id;
    }
}
