package com.huskydreaming.husbandry.core.service.livestock;

import com.huskydreaming.husbandry.api.model.livestock.Species;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The species Husbandry keeps. Animals of every other species are left alone. */
public final class SpeciesCatalog {

    /** Common farm animals, each with a rare trait of its own. */
    public static final SpeciesCatalog DEFAULT = new SpeciesCatalog(List.of(
            new Species("cow", "rich_milk"),
            new Species("sheep", "golden_fleece"),
            new Species("pig", "truffle_snout"),
            new Species("chicken", "double_yolk"),
            new Species("goat", "sure_foot"),
            new Species("rabbit", "lucky_foot")));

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
