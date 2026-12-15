package com.huskydreaming.husbandry.core.service.ledger;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.mood.Feeling;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Everything the Farmer's Ledger shows about one animal. Players see star grades and plain facts, never genes.
 *
 * @param name           its name tag, or null if it has none
 * @param species        its species id, such as {@code sheep}
 * @param sex            female or male
 * @param grades         each trait's grade, from {@value GenePair#MIN_GRADE} to {@value GenePair#MAX_GRADE} stars
 * @param mood           how it feels now
 * @param mother         null for a founder, which has no known parents
 * @param father         null for a founder
 * @param rareTrait      the id of its species' rare trait, such as {@code golden_fleece}
 * @param rareTraitState whether the rare trait shows, is carried, or neither
 */
public record AnimalPage(
        UUID id,
        @Nullable String name,
        String species,
        Sex sex,
        int generation,
        Map<Trait, Integer> grades,
        Feeling mood,
        @Nullable Parent mother,
        @Nullable Parent father,
        String rareTrait,
        RareTraitState rareTraitState) {

    public AnimalPage {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(sex, "sex");
        Objects.requireNonNull(mood, "mood");
        Objects.requireNonNull(rareTrait, "rareTrait");
        Objects.requireNonNull(rareTraitState, "rareTraitState");
        grades = Map.copyOf(grades);
        if ((mother == null) != (father == null)) {
            throw new IllegalArgumentException("An animal has both parents or neither");
        }
    }

    /** Whether it is a founder: an animal Husbandry first saw grown, whose parents nobody knows. */
    public boolean founder() {
        return mother == null;
    }

    /** The trait's star grade, or 0 if the animal doesn't have the trait. */
    public int grade(Trait trait) {
        return grades.getOrDefault(trait, 0);
    }
}
