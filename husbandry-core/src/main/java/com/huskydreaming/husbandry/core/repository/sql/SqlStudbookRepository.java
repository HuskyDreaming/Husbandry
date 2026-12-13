package com.huskydreaming.husbandry.core.repository.sql;

import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.repository.StudbookRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Keeps the studbook in Husbandry's {@link Database}, whichever kind it is. */
public final class SqlStudbookRepository implements StudbookRepository {

    private final Database database;
    private final SafeDecoder decoder;
    private final String upsert;
    private final String select;

    public SqlStudbookRepository(Database database, SafeDecoder decoder) {
        this.database = database;
        this.decoder = decoder;
        var table = database.table(StudbookRow.TABLE);
        upsert = database.type().upsert(table, StudbookRow.COLUMNS, "id");
        select = "SELECT " + String.join(", ", StudbookRow.COLUMNS) + " FROM " + table + " ";
    }

    @Override
    public void save(StudbookEntry entry) {
        var row = StudbookRow.from(entry);
        database.execute(connection -> {
            try (var statement = connection.prepareStatement(upsert)) {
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
            try (var statement = connection.prepareStatement(select + condition)) {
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
