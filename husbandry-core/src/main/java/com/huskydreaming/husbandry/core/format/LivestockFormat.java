package com.huskydreaming.husbandry.core.format;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.time.Instant;
import java.util.UUID;
import lombok.experimental.UtilityClass;

/**
 * The layout of a living animal's data, stored on the animal under {@value #NAME}:
 * <pre>{@code
 * {
 *   version: 2, species: "sheep", sex: "female", generation: 3, born_at: 1765612800000,
 *   genome: { ... see GenomeFormat ... },
 *   origin: { ... see OriginFormat ... }
 * }
 * }</pre>
 * The animal's id isn't stored, because it is always the id of the animal the data is on. If an animal is copied,
 * the copy gets its own id and is treated as a twin with the same parents and genes.
 *
 * <p>Version 1, from before Husbandry 0.6.0, has no sex. Its animals get the one {@link LegacySex} works out.
 */
@UtilityClass
public class LivestockFormat {

    /** The name the data is stored under on the animal. */
    public static final String NAME = "livestock";

    /** Bump this when the layout changes, and teach {@link #read} to upgrade the old layout. */
    public static final int VERSION = 2;

    private static final int WITHOUT_SEX = 1;

    private static final String SPECIES = "species";
    private static final String SEX = "sex";
    private static final String GENERATION = "generation";
    private static final String BORN_AT = "born_at";
    private static final String GENOME = "genome";
    private static final String ORIGIN = "origin";

    public static DataTree write(Livestock livestock) {
        return DataTree.builder()
                .putInt(FormatVersion.KEY, VERSION)
                .putString(SPECIES, livestock.species())
                .putString(SEX, livestock.sex().id())
                .putInt(GENERATION, livestock.generation())
                .putLong(BORN_AT, livestock.bornAt().toEpochMilli())
                .putTree(GENOME, GenomeFormat.write(livestock.genome()))
                .putTree(ORIGIN, OriginFormat.write(livestock.origin()))
                .build();
    }

    public static Livestock read(UUID id, DataTree tree) {
        int version = FormatVersion.read(tree, WITHOUT_SEX, VERSION);
        var species = tree.getString(SPECIES);
        var genome = GenomeFormat.read(tree.getTree(GENOME));
        return Livestock.builder()
                .id(id)
                .species(species)
                .sex(version == WITHOUT_SEX ? LegacySex.of(id, species, genome) : readSex(tree))
                .generation(tree.getInt(GENERATION))
                .bornAt(Instant.ofEpochMilli(tree.getLong(BORN_AT)))
                .genome(genome)
                .origin(OriginFormat.read(tree.getTree(ORIGIN)))
                .build();
    }

    private static Sex readSex(DataTree tree) {
        var id = tree.getString(SEX);
        return Sex.fromId(id).orElseThrow(() -> new CorruptDataException("'" + id + "' isn't a sex"));
    }
}
