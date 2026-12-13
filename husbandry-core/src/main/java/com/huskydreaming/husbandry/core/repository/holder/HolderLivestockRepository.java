package com.huskydreaming.husbandry.core.repository.holder;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.format.LivestockFormat;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/** Stores each animal's data on the animal, through its {@link AnimalHolder}. */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public final class HolderLivestockRepository implements LivestockRepository {

    private final SafeDecoder decoder;

    @Override
    public Optional<Livestock> find(AnimalHolder animal) {
        return decoder.read(animal::describe, () -> animal.read(LivestockFormat.NAME)
                .map(tree -> LivestockFormat.read(animal.id(), tree)));
    }

    @Override
    public void save(AnimalHolder animal, Livestock livestock) {
        if (!animal.id().equals(livestock.id())) {
            throw new IllegalArgumentException(
                    "Data for animal " + livestock.id() + " can't be saved on " + animal.describe());
        }
        animal.write(LivestockFormat.NAME, LivestockFormat.write(livestock));
    }

    @Override
    public void delete(AnimalHolder animal) {
        animal.remove(LivestockFormat.NAME);
    }
}
