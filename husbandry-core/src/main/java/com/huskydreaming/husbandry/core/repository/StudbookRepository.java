package com.huskydreaming.husbandry.core.repository;

import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The studbook: a permanent record of every animal Husbandry has tracked, alive or dead.
 *
 * <p>Entries are never deleted, which is why there is no delete method. When an animal dies, save its entry again
 * with a {@link com.huskydreaming.husbandry.api.model.studbook.DeadStatus dead status}.
 *
 * <p>Every call blocks while the database works, so make them off the server's main thread.
 */
public interface StudbookRepository {

    /** Adds the entry, or replaces the entry with the same id. */
    void save(StudbookEntry entry);

    Optional<StudbookEntry> find(UUID id);

    /** The entries for these ids, in no particular order. Ids with no entry are left out. */
    List<StudbookEntry> findAll(Collection<UUID> ids);

    /** Every animal with this parent, oldest first. */
    List<StudbookEntry> findChildren(UUID parentId);
}
