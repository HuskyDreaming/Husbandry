package com.huskydreaming.husbandry.core.repository;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.util.Optional;

/** Data on living animals, stored on each animal so it loads and unloads with it. */
public interface LivestockRepository {

    /** The animal's data, or empty if Husbandry hasn't tracked it yet or its data is damaged. */
    Optional<Livestock> find(AnimalHolder animal);

    /** @throws IllegalArgumentException if the data belongs to a different animal */
    void save(AnimalHolder animal, Livestock livestock);

    void delete(AnimalHolder animal);
}
