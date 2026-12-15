package com.huskydreaming.husbandry.core.repository.holder;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.format.MoodFormat;
import com.huskydreaming.husbandry.core.repository.MoodRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import lombok.RequiredArgsConstructor;

/**
 * Stores each animal's mood on it, through its {@link AnimalHolder}. A {@link Mood#calm() calm} mood isn't stored at
 * all, so only animals whose mood has changed carry mood data.
 */
@RequiredArgsConstructor
public final class HolderMoodRepository implements MoodRepository {

    private final SafeDecoder decoder;

    @Override
    public Mood find(AnimalHolder animal) {
        return decoder.read(animal::describe, () -> animal.read(MoodFormat.NAME).map(MoodFormat::read))
                .orElse(Mood.CALM);
    }

    @Override
    public void save(AnimalHolder animal, Mood mood) {
        if (mood.calm()) {
            animal.remove(MoodFormat.NAME);
        } else {
            animal.write(MoodFormat.NAME, MoodFormat.write(mood));
        }
    }
}
