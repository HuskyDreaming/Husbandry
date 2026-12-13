package com.huskydreaming.husbandry.api.model.livestock;

import java.util.Set;
import java.util.UUID;

/**
 * The origin of an animal with no recorded parents. It spawned naturally, came from a spawn egg, or existed before
 * Husbandry was installed. Founders start a family line at generation 0.
 *
 * <p>Use the shared {@link Origin#FOUNDER} rather than making new ones.
 */
public record FounderOrigin() implements Origin {

    @Override
    public Set<UUID> parents() {
        return Set.of();
    }

    @Override
    public Set<UUID> ancestors() {
        return Set.of();
    }
}
