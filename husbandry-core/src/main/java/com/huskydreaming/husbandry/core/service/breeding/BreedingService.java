package com.huskydreaming.husbandry.core.service.breeding;

import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.genetics.Inheritance;
import com.huskydreaming.husbandry.core.genetics.Kinship;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.time.Clock;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Breeds the animals Husbandry keeps: gives each newborn genes from both parents, and records its family.
 *
 * <p>Call it on the thread that owns the animals.
 */
@RequiredArgsConstructor
public final class BreedingService {

    private final LivestockService livestock;
    private final Inheritance inheritance;
    private final Clock clock;

    /**
     * Gives a newborn its genes and family, saves them on it, and records it in the studbook. Both parents are added
     * to the studbook too, so the newborn's page can always name them. A parent Husbandry hasn't seen before becomes a
     * founder first.
     *
     * @return the newborn's data, or empty if Husbandry doesn't keep this species
     */
    public Optional<Livestock> breed(AnimalHolder mother, AnimalHolder father, AnimalHolder newborn) {
        if (!livestock.keeps(newborn)) {
            return Optional.empty();
        }

        var mum = livestock.track(mother);
        var dad = livestock.track(father);
        if (mum.isEmpty() || dad.isEmpty()) {
            return Optional.empty();
        }
        livestock.addToStudbook(mother, mum.get());
        livestock.addToStudbook(father, dad.get());

        var young = youngOf(mum.get(), dad.get(), newborn);
        livestock.add(newborn, young);
        return Optional.of(young);
    }

    private Livestock youngOf(Livestock mother, Livestock father, AnimalHolder newborn) {
        return Livestock.builder()
                .id(newborn.id())
                .species(newborn.species())
                .genome(inheritance.childOf(mother.genome(), father.genome(), Kinship.between(mother, father)))
                .origin(new BredOrigin(mother.id(), father.id(), grandparents(mother, father)))
                .generation(Math.max(mother.generation(), father.generation()) + 1)
                .bornAt(clock.instant())
                .build();
    }

    private static Set<UUID> grandparents(Livestock mother, Livestock father) {
        var grandparents = new HashSet<>(mother.origin().parents());
        grandparents.addAll(father.origin().parents());
        return grandparents;
    }
}
