package com.huskydreaming.husbandry.core.service.breeding;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.core.genetics.Inheritance;
import com.huskydreaming.husbandry.core.genetics.Kinship;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesCatalog;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.time.Clock;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * Breeds the animals Husbandry keeps: gives each newborn genes from both parents, and records its family. It takes a
 * female and a male to have young.
 *
 * <p>Call it on the thread that owns the animals.
 */
@RequiredArgsConstructor
public final class BreedingService {

    private final SpeciesCatalog catalog;
    private final LivestockService livestock;
    private final Inheritance inheritance;
    private final Clock clock;

    /**
     * The sex two animals share when it stops them having young together: two females or two males. An animal
     * Husbandry hasn't seen before becomes a founder first.
     *
     * @return empty when they are a female and a male, or when Husbandry doesn't keep their species
     */
    public Optional<Sex> sharedSex(AnimalHolder first, AnimalHolder second) {
        var one = livestock.track(first);
        var other = livestock.track(second);
        if (one.isEmpty() || other.isEmpty() || one.get().sex() != other.get().sex()) {
            return Optional.empty();
        }
        return Optional.of(one.get().sex());
    }

    /**
     * Gives a newborn its sex, genes and family, saves them on it, and records it in the studbook. The parents can
     * come in either order: the female is its mother and the male its father. Both are added to the studbook too, so
     * the newborn's page can always name them. A parent Husbandry hasn't seen before becomes a founder first.
     *
     * @return the newborn's data, or empty if Husbandry doesn't keep this species or the parents are the same sex
     */
    public Optional<Livestock> breed(AnimalHolder parent, AnimalHolder partner, AnimalHolder newborn) {
        var species = catalog.find(newborn.species());
        var first = livestock.track(parent);
        var second = livestock.track(partner);
        if (species.isEmpty() || first.isEmpty() || second.isEmpty() || first.get().sex() == second.get().sex()) {
            return Optional.empty();
        }

        boolean firstIsMother = first.get().sex() == Sex.FEMALE;
        var mother = firstIsMother ? first.get() : second.get();
        var father = firstIsMother ? second.get() : first.get();
        livestock.addToStudbook(firstIsMother ? parent : partner, mother);
        livestock.addToStudbook(firstIsMother ? partner : parent, father);

        var young = youngOf(species.get(), mother, father, newborn);
        livestock.add(newborn, young);
        return Optional.of(young);
    }

    private Livestock youngOf(Species species, Livestock mother, Livestock father, AnimalHolder newborn) {
        var sex = inheritance.sex();
        var genome = inheritance.childOf(species, mother.genome(), father.genome(), sex,
                Kinship.between(mother, father));
        return Livestock.builder()
                .id(newborn.id())
                .species(species.id())
                .sex(sex)
                .genome(genome)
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
