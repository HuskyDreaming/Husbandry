package com.huskydreaming.husbandry.api.model.livestock;

import java.util.Set;
import java.util.UUID;

/** Where an animal came from: a {@link FounderOrigin founder} with no known parents, or {@link BredOrigin bred}. */
public sealed interface Origin permits FounderOrigin, BredOrigin {

    /** The origin every founder shares. */
    FounderOrigin FOUNDER = new FounderOrigin();

    /** The ids of its parents. Empty for founders. */
    Set<UUID> parents();

    /** The ids of its known parents and grandparents. Empty for founders. */
    Set<UUID> ancestors();
}
