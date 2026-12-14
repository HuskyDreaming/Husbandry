package com.huskydreaming.husbandry.api.model;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.livestock.Origin;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Sample data for tests, built around one sheep family:
 * <pre>
 * Grandmother × Grandfather   (founders, generation 0)
 *          │
 *        Daisy  ×  Old Tom    (Daisy generation 1, Old Tom a founder)
 *              │
 *           Bramble           (generation 2)
 * </pre>
 */
public final class Samples {

    public static final UUID GRANDMOTHER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final UUID GRANDFATHER = UUID.fromString("00000000-0000-0000-0000-000000000002");
    public static final UUID DAISY = UUID.fromString("00000000-0000-0000-0000-000000000003");
    public static final UUID OLD_TOM = UUID.fromString("00000000-0000-0000-0000-000000000004");
    public static final UUID BRAMBLE = UUID.fromString("00000000-0000-0000-0000-000000000005");

    public static final Instant BORN = Instant.parse("2026-12-01T12:00:00Z");

    private Samples() {
    }

    /** 4-star size, 3-star wool and 5-star fertility, secretly carrying golden fleece. */
    public static Genome sheepGenome() {
        return Genome.builder()
                .trait(Trait.SIZE, GenePair.of(5, 3))
                .trait(Trait.YIELD, GenePair.of(4, 2))
                .trait(Trait.FERTILITY, GenePair.of(5, 5))
                .rareTrait("golden_fleece", Genome.ONE_COPY)
                .build();
    }

    /** A ewe that secretly carries golden fleece, as {@link #sheepGenome()}. */
    public static Livestock founder(UUID id) {
        return founder(id, Sex.FEMALE);
    }

    /** A founder sheep of this sex. A ram shows the golden fleece its genome carries, having only one X chromosome. */
    public static Livestock founder(UUID id, Sex sex) {
        return Livestock.builder()
                .id(id)
                .species("sheep")
                .sex(sex)
                .genome(sheepGenome())
                .origin(Origin.FOUNDER)
                .generation(0)
                .bornAt(BORN)
                .build();
    }

    public static Livestock daisy() {
        return founder(DAISY).toBuilder()
                .origin(new BredOrigin(GRANDMOTHER, GRANDFATHER, Set.of()))
                .generation(1)
                .build();
    }

    public static Livestock bramble() {
        return founder(BRAMBLE).toBuilder()
                .origin(new BredOrigin(DAISY, OLD_TOM, Set.of(GRANDMOTHER, GRANDFATHER)))
                .generation(2)
                .bornAt(BORN.plusSeconds(3600))
                .build();
    }

    public static CropStrain wheat() {
        return new CropStrain("wheat", Genome.builder()
                .trait(Trait.YIELD, GenePair.of(4, 4))
                .trait(Trait.GROWTH, GenePair.of(2, 3))
                .build());
    }
}
