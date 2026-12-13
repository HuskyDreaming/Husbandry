package com.huskydreaming.husbandry.core.service.livestock;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.livestock.Origin;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.core.genetics.Inheritance;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.service.studbook.StudbookService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.time.Clock;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * Looks after the animals Husbandry keeps: gives each one genes the first time Husbandry sees it, and keeps its
 * studbook entry up to date.
 *
 * <p>Call it on the thread that owns the animal. It never waits for the database; studbook changes happen in the
 * background.
 */
@RequiredArgsConstructor
public final class LivestockService {

    private final SpeciesCatalog catalog;
    private final LivestockRepository repository;
    private final StudbookService studbook;
    private final Inheritance inheritance;
    private final Clock clock;

    /** Whether Husbandry keeps animals of this one's species. */
    public boolean keeps(AnimalHolder animal) {
        return catalog.find(animal.species()).isPresent();
    }

    /** The animal's data, or empty if Husbandry hasn't tracked it yet. */
    public Optional<Livestock> find(AnimalHolder animal) {
        return repository.find(animal);
    }

    /**
     * The animal's data. An animal Husbandry hasn't seen before becomes a founder, with random genes, saved on the
     * animal and in the studbook.
     *
     * @return empty if Husbandry doesn't keep the animal's species
     */
    public Optional<Livestock> track(AnimalHolder animal) {
        return catalog.find(animal.species()).map(species -> repository.find(animal)
                .orElseGet(() -> addFounder(animal, species)));
    }

    /** Saves a new animal's data on it and adds it to the studbook, with its name tag. */
    public void add(AnimalHolder animal, Livestock livestock) {
        repository.save(animal, livestock);
        studbook.register(livestock, clean(animal.name()));
    }

    /**
     * Records a new name tag in the studbook. Does nothing for an animal Husbandry doesn't track: it gets its name
     * when it is tracked.
     *
     * @param name the new name, which the animal may not have yet, such as while a name tag is being used
     */
    public void recordName(AnimalHolder animal, @Nullable String name) {
        if (keeps(animal)) {
            repository.find(animal).ifPresent(livestock -> studbook.recordName(livestock, clean(name)));
        }
    }

    /** Marks the animal dead in the studbook, with its name tag. Does nothing for an animal Husbandry doesn't track. */
    public void recordDeath(AnimalHolder animal, DeathCause cause) {
        if (keeps(animal)) {
            repository.find(animal).ifPresent(livestock ->
                    studbook.recordDeath(livestock, clean(animal.name()), new DeadStatus(clock.instant(), cause)));
        }
    }

    private static @Nullable String clean(@Nullable String name) {
        return name == null || name.isBlank() ? null : name.strip();
    }

    private Livestock addFounder(AnimalHolder animal, Species species) {
        var founder = Livestock.builder()
                .id(animal.id())
                .species(species.id())
                .genome(inheritance.founder(species))
                .origin(Origin.FOUNDER)
                .generation(0)
                .bornAt(clock.instant())
                .build();
        add(animal, founder);
        return founder;
    }
}
