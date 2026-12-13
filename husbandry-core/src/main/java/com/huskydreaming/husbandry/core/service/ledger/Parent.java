package com.huskydreaming.husbandry.core.service.ledger;

import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A parent as the Ledger shows it, from the studbook, which keeps parents after they die.
 *
 * @param name  its name tag, or null if it has none
 * @param alive false once it has died
 */
public record Parent(UUID id, @Nullable String name, boolean alive) {

    public Parent {
        Objects.requireNonNull(id, "id");
    }

    static Parent from(StudbookEntry entry) {
        return new Parent(entry.id(), entry.name(), entry.isAlive());
    }

    /** A parent the studbook has no entry for. It never happens unless the database lost data. */
    static Parent unrecorded(UUID id) {
        return new Parent(id, null, true);
    }
}
