package com.huskydreaming.husbandry.core.storage.holder;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An animal that can carry Husbandry's data. */
public interface AnimalHolder extends DataHolder {

    /** The animal's entity UUID. */
    UUID id();

    /** The animal's species: its entity type without a namespace, such as {@code sheep}. */
    String species();

    /** Its name tag as plain text without surrounding spaces, or null if it has none. */
    @Nullable String name();
}
