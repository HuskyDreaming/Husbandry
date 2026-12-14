package com.huskydreaming.husbandry.core.repository.sql;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.livestock.Origin;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.api.model.studbook.LifeStatus;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.format.LegacySex;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * One row of the {@code studbook} table, exactly as stored. This is the only place that knows how rows and
 * {@link StudbookEntry studbook entries} relate.
 *
 * @param grandparents comma-separated ids, or an empty string for none
 * @param diedAt       null while the animal is alive
 * @param sex          null for an animal recorded before Husbandry 0.6.0, which gets the sex {@link LegacySex} works
 *                     out. Saving it again fills it in.
 */
record StudbookRow(
        String id,
        String species,
        @Nullable String name,
        int generation,
        long bornAt,
        @Nullable String motherId,
        @Nullable String fatherId,
        String grandparents,
        String genome,
        @Nullable Long diedAt,
        @Nullable String deathCause,
        @Nullable String sex) {

    /** The table's name, before the configured prefix. */
    static final String TABLE = "studbook";

    /** The table's columns, in the order {@link #bind} fills them. */
    static final List<String> COLUMNS = List.of("id", "species", "name", "generation", "born_at", "mother_id",
            "father_id", "grandparents", "genome", "died_at", "death_cause", "sex");

    static StudbookRow from(StudbookEntry entry) {
        var animal = entry.animal();
        String motherId = null;
        String fatherId = null;
        var grandparents = "";
        if (animal.origin() instanceof BredOrigin bred) {
            motherId = bred.mother().toString();
            fatherId = bred.father().toString();
            grandparents = bred.grandparents().stream().map(UUID::toString).sorted().collect(Collectors.joining(","));
        }
        Long diedAt = null;
        String deathCause = null;
        if (entry.status() instanceof DeadStatus dead) {
            diedAt = dead.diedAt().toEpochMilli();
            deathCause = dead.cause().name();
        }
        return new StudbookRow(
                animal.id().toString(),
                animal.species(),
                entry.name(),
                animal.generation(),
                animal.bornAt().toEpochMilli(),
                motherId,
                fatherId,
                grandparents,
                GenomeText.format(animal.genome()),
                diedAt,
                deathCause,
                animal.sex().id());
    }

    static StudbookRow read(ResultSet result) throws SQLException {
        long diedAt = result.getLong("died_at");
        boolean alive = result.wasNull();
        return new StudbookRow(
                result.getString("id"),
                result.getString("species"),
                result.getString("name"),
                result.getInt("generation"),
                result.getLong("born_at"),
                result.getString("mother_id"),
                result.getString("father_id"),
                result.getString("grandparents"),
                result.getString("genome"),
                alive ? null : diedAt,
                result.getString("death_cause"),
                result.getString("sex"));
    }

    void bind(PreparedStatement statement) throws SQLException {
        statement.setString(1, id);
        statement.setString(2, species);
        statement.setString(3, name);
        statement.setInt(4, generation);
        statement.setLong(5, bornAt);
        statement.setString(6, motherId);
        statement.setString(7, fatherId);
        statement.setString(8, grandparents);
        statement.setString(9, genome);
        if (diedAt == null) {
            statement.setNull(10, Types.BIGINT);
        } else {
            statement.setLong(10, diedAt);
        }
        statement.setString(11, deathCause);
        statement.setString(12, sex);
    }

    /** @throws CorruptDataException or {@link IllegalArgumentException} if the row's values don't make sense */
    StudbookEntry toEntry() {
        var animalId = UUID.fromString(id);
        var genes = GenomeText.parse(genome);
        var animal = Livestock.builder()
                .id(animalId)
                .species(species)
                .sex(sex == null ? LegacySex.of(animalId, species, genes) : recordedSex())
                .genome(genes)
                .origin(origin())
                .generation(generation)
                .bornAt(Instant.ofEpochMilli(bornAt))
                .build();
        return new StudbookEntry(animal, name, status());
    }

    private Sex recordedSex() {
        return Sex.fromId(Objects.requireNonNull(sex))
                .orElseThrow(() -> new CorruptDataException("Row " + id + " has '" + sex + "' as its sex"));
    }

    private Origin origin() {
        if (motherId == null && fatherId == null) {
            return Origin.FOUNDER;
        }
        if (motherId == null || fatherId == null) {
            throw new CorruptDataException("Row " + id + " has only one parent");
        }
        return new BredOrigin(UUID.fromString(motherId), UUID.fromString(fatherId), parseIds(grandparents));
    }

    private LifeStatus status() {
        if (diedAt == null) {
            return LifeStatus.ALIVE;
        }
        if (deathCause == null) {
            throw new CorruptDataException("Row " + id + " has a death time but no cause");
        }
        return new DeadStatus(Instant.ofEpochMilli(diedAt), DeathCause.valueOf(deathCause));
    }

    private static Set<UUID> parseIds(String ids) {
        if (ids.isEmpty()) {
            return Set.of();
        }
        return Arrays.stream(ids.split(",")).map(UUID::fromString).collect(Collectors.toUnmodifiableSet());
    }
}
