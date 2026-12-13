package com.huskydreaming.husbandry.api.model.studbook;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import java.util.Objects;
import java.util.UUID;
import lombok.Builder;
import lombok.With;
import org.jspecify.annotations.Nullable;

/**
 * An animal's permanent record in the studbook.
 *
 * <p>Entries are never deleted. When an animal dies its entry stays, marked {@link DeadStatus dead}, so its
 * descendants can always show where they came from.
 *
 * @param animal the animal's data, as it was when this entry was last saved
 * @param name   the animal's name tag, or null if it never had one
 */
@With
@Builder(toBuilder = true)
public record StudbookEntry(Livestock animal, @Nullable String name, LifeStatus status) {

    public StudbookEntry {
        Objects.requireNonNull(animal, "animal");
        Objects.requireNonNull(status, "status");
        if (name != null && name.isBlank()) {
            throw new IllegalArgumentException("A name can't be blank; use null for an animal with no name");
        }
    }

    /** A new entry for a living animal with no name. */
    public static StudbookEntry of(Livestock animal) {
        return new StudbookEntry(animal, null, LifeStatus.ALIVE);
    }

    public UUID id() {
        return animal.id();
    }

    public boolean isAlive() {
        return status.isAlive();
    }
}
