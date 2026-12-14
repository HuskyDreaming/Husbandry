package com.huskydreaming.husbandry.core.service.livestock;

import com.huskydreaming.husbandry.api.model.genetics.SexChromosomes;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The species Husbandry keeps. Animals of every other species are left alone. */
public final class SpeciesCatalog {

    /** Common farm animals, each with a rare trait of its own. Chickens are birds; the rest are mammals. */
    public static final SpeciesCatalog DEFAULT = new SpeciesCatalog(List.of(
            new Species(SpeciesIds.COW, RareTraits.RICH_MILK, SexChromosomes.XY),
            new Species(SpeciesIds.SHEEP, RareTraits.GOLDEN_FLEECE, SexChromosomes.XY),
            new Species(SpeciesIds.PIG, RareTraits.TRUFFLE_SNOUT, SexChromosomes.XY),
            new Species(SpeciesIds.CHICKEN, RareTraits.DOUBLE_YOLK, SexChromosomes.ZW),
            new Species(SpeciesIds.GOAT, RareTraits.SURE_FOOT, SexChromosomes.XY),
            new Species(SpeciesIds.RABBIT, RareTraits.LUCKY_FOOT, SexChromosomes.XY)));

    private final Map<String, Species> byId;

    /** @throws IllegalStateException if two species have the same id */
    public SpeciesCatalog(Collection<Species> species) {
        byId = species.stream().collect(Collectors.toUnmodifiableMap(Species::id, Function.identity()));
    }

    public Optional<Species> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Collection<Species> all() {
        return byId.values();
    }
}
