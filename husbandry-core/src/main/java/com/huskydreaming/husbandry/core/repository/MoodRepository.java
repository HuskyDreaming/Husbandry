package com.huskydreaming.husbandry.core.repository;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;

/** Each animal's mood, stored on it. */
public interface MoodRepository {

    /**
     * The animal's mood as it was last saved. Every animal has one: one whose mood never changed, or with damaged data,
     * is {@link Mood#CALM}.
     */
    Mood find(AnimalHolder animal);

    void save(AnimalHolder animal, Mood mood);
}
