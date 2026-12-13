package com.huskydreaming.husbandry.core.repository.sql;

import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.repository.StudbookRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Keeps the studbook in Husbandry's SQLite {@link Database}. */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class SqliteStudbookRepository implements StudbookRepository {

    private static final String UPSERT = """
            INSERT INTO studbook (%s) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                species      = excluded.species,
                name         = excluded.name,
                generation   = excluded.generation,
                born_at      = excluded.born_at,
                mother_id    = excluded.mother_id,
                father_id    = excluded.father_id,
                grandparents = excluded.grandparents,
                genome       = excluded.genome,
                died_at      = excluded.died_at,
                death_cause  = excluded.death_cause
            """.formatted(StudbookRow.COLUMNS);

    private static final String SELECT = "SELECT " + StudbookRow.COLUMNS + " FROM studbook ";

    private final Database database;
    private final SafeDecoder decoder;

    @Override
    public void save(StudbookEntry entry) {
        var row = StudbookRow.from(entry);
        database.execute(connection -> {
            try (var statement = connection.prepareStatement(UPSERT)) {
                row.bind(statement);
                statement.executeUpdate();
            }
        });
    }

    @Override
    public Optional<StudbookEntry> find(UUID id) {
        return select("WHERE id = ?", List.of(id.toString())).stream().findFirst().flatMap(this::toEntry);
    }

    @Override
    public List<StudbookEntry> findAll(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        var placeholders = String.join(", ", Collections.nCopies(ids.size(), "?"));
        var parameters = ids.stream().map(UUID::toString).toList();
        return toEntries(select("WHERE id IN (" + placeholders + ")", parameters));
    }

    @Override
    public List<StudbookEntry> findChildren(UUID parentId) {
        var id = parentId.toString();
        return toEntries(select("WHERE mother_id = ? OR father_id = ? ORDER BY born_at, id", List.of(id, id)));
    }

    private List<StudbookRow> select(String condition, List<String> parameters) {
        return database.query(connection -> {
            try (var statement = connection.prepareStatement(SELECT + condition)) {
                for (int index = 0; index < parameters.size(); index++) {
                    statement.setString(index + 1, parameters.get(index));
                }
                try (var result = statement.executeQuery()) {
                    var rows = new ArrayList<StudbookRow>();
                    while (result.next()) {
                        rows.add(StudbookRow.read(result));
                    }
                    return rows;
                }
            }
        });
    }

    private List<StudbookEntry> toEntries(List<StudbookRow> rows) {
        return rows.stream().map(this::toEntry).flatMap(Optional::stream).toList();
    }

    private Optional<StudbookEntry> toEntry(StudbookRow row) {
        return decoder.read(() -> "studbook entry " + row.id(), () -> Optional.of(row.toEntry()));
    }
}
