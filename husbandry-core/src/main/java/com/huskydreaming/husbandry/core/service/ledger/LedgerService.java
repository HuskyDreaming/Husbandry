package com.huskydreaming.husbandry.core.service.ledger;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.api.model.livestock.FounderOrigin;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.api.model.mood.Feeling;
import com.huskydreaming.husbandry.api.model.studbook.StudbookEntry;
import com.huskydreaming.husbandry.core.service.crop.CropService;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesCatalog;
import com.huskydreaming.husbandry.core.service.mood.MoodService;
import com.huskydreaming.husbandry.core.service.soil.SoilService;
import com.huskydreaming.husbandry.core.service.studbook.StudbookService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import com.huskydreaming.husbandry.core.storage.holder.CropHolder;
import com.huskydreaming.husbandry.core.storage.holder.SoilHolder;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/** Writes the Farmer's Ledger's pages: what a player sees when they read an animal, a crop or farmland with it. */
@RequiredArgsConstructor
public final class LedgerService {

    private final SpeciesCatalog catalog;
    private final LivestockService livestock;
    private final StudbookService studbook;
    private final CropService crops;
    private final SoilService soil;
    private final MoodService moods;

    /** Whether the Ledger has a page for this animal: whether Husbandry keeps its species. */
    public boolean hasPage(AnimalHolder animal) {
        return livestock.keeps(animal);
    }

    /**
     * Reads the animal's page, with its mood as it is now. An animal Husbandry hasn't seen before becomes a founder,
     * just as when it first breeds, and its name tag is brought up to date in the studbook.
     *
     * <p>Call it on the thread that owns the animal. The page is finished in the background, once the studbook has
     * found the parents, so hand it back to the reader's thread to show it.
     *
     * @throws IllegalArgumentException if the Ledger {@link #hasPage has no page} for the animal
     */
    public CompletableFuture<AnimalPage> read(AnimalHolder animal) {
        var tracked = livestock.track(animal).orElseThrow(() ->
                new IllegalArgumentException("Husbandry doesn't keep " + animal.describe()));
        var species = catalog.find(tracked.species()).orElseThrow();
        var name = animal.name();
        var mood = moods.find(animal).feeling();
        livestock.recordName(animal, name);
        return studbook.findAll(tracked.origin().parents())
                .thenApply(parents -> page(tracked, name, mood, species, parents));
    }

    /**
     * Reads a planted crop's page: its strain's grades, if it has a strain, and the soil it grows in. Call it on the
     * thread that owns the crop.
     *
     * @param cropId   the crop's block type, such as {@code wheat}
     * @param farmland the farmland the crop grows in
     * @param now      the game time in the crop's world, in ticks
     */
    public CropPage read(CropHolder crop, String cropId, SoilHolder farmland, long now) {
        var grades = new EnumMap<Trait, Integer>(Trait.class);
        crops.find(crop, cropId).ifPresent(strain ->
                strain.genome().traits().forEach((trait, gene) -> grades.put(trait, gene.grade())));
        return new CropPage(cropId, grades, read(farmland, now));
    }

    /**
     * Reads the soil of a block of farmland, for its own page or a crop's. Call it on the thread that owns the
     * farmland.
     *
     * @param now the game time in the farmland's world, in ticks
     */
    public SoilPage read(SoilHolder farmland, long now) {
        var found = soil.find(farmland, now);
        return new SoilPage(soil.grade(found), found.lastCrop());
    }

    private static AnimalPage page(Livestock animal, @Nullable String name, Feeling mood, Species species,
                                   List<StudbookEntry> parents) {
        var grades = new EnumMap<Trait, Integer>(Trait.class);
        animal.genome().traits().forEach((trait, gene) -> grades.put(trait, gene.grade()));
        var rareTrait = species.rareTrait();
        var state = RareTraitState.of(animal.genome(), rareTrait, species.chromosomes().copies(animal.sex()));
        return switch (animal.origin()) {
            case FounderOrigin _ -> new AnimalPage(animal.id(), name, species.id(), animal.sex(),
                    animal.generation(), grades, mood, null, null, rareTrait, state);
            case BredOrigin bred -> {
                var entries = parents.stream()
                        .collect(Collectors.toMap(StudbookEntry::id, Function.identity()));
                var mother = bred.mother();
                var father = bred.father();
                // Animals bred before Husbandry 0.6.0 have their parents in the order the game gave them.
                if (is(entries, mother, Sex.MALE) && is(entries, father, Sex.FEMALE)) {
                    mother = bred.father();
                    father = bred.mother();
                }
                yield new AnimalPage(animal.id(), name, species.id(), animal.sex(), animal.generation(), grades,
                        mood, parent(mother, entries), parent(father, entries), rareTrait, state);
            }
        };
    }

    private static boolean is(Map<UUID, StudbookEntry> entries, UUID id, Sex sex) {
        var entry = entries.get(id);
        return entry != null && entry.animal().sex() == sex;
    }

    private static Parent parent(UUID id, Map<UUID, StudbookEntry> entries) {
        var entry = entries.get(id);
        return entry == null ? Parent.unrecorded(id) : Parent.from(entry);
    }
}
