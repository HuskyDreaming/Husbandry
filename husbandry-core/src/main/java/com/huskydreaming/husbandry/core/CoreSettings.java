package com.huskydreaming.husbandry.core;

import com.huskydreaming.husbandry.core.genetics.GeneticsRules;
import com.huskydreaming.husbandry.core.service.crop.CropRules;
import com.huskydreaming.husbandry.core.service.effect.EffectRules;
import com.huskydreaming.husbandry.core.service.effect.RareTraitRules;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesCatalog;
import com.huskydreaming.husbandry.core.service.mood.MoodRules;
import com.huskydreaming.husbandry.core.service.soil.SoilRules;
import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
import lombok.With;

/**
 * The settings Husbandry's core is built with.
 *
 * @param clock      tells the time of births and deaths
 * @param random     decides inheritance and every chance in the rules. It must be safe to use from several threads at
 *                   once, because on Folia animals in different regions breed at the same time.
 * @param genetics   the chances behind inheritance
 * @param species    the species Husbandry keeps
 * @param effects    what each star grade does for animals
 * @param rareTraits what each rare trait does in the world
 * @param crops      what each star grade does for crops
 * @param soil       how soil wears out and recovers, and what its grades do
 * @param mood       how animals' moods change, and what each mood does
 */
@With
public record CoreSettings(
        Clock clock,
        RandomGenerator random,
        GeneticsRules genetics,
        SpeciesCatalog species,
        EffectRules effects,
        RareTraitRules rareTraits,
        CropRules crops,
        SoilRules soil,
        MoodRules mood) {

    /** Each thread rolls its own numbers, so no two threads ever share one generator. */
    private static final RandomGenerator THREAD_SAFE_RANDOM = () -> ThreadLocalRandom.current().nextLong();

    /** The settings Husbandry comes with. A server's own balance starts from these. */
    public static final CoreSettings DEFAULT =
            new CoreSettings(Clock.systemUTC(), THREAD_SAFE_RANDOM, GeneticsRules.DEFAULT, SpeciesCatalog.DEFAULT,
                    EffectRules.DEFAULT, RareTraitRules.DEFAULT, CropRules.DEFAULT, SoilRules.DEFAULT,
                    MoodRules.DEFAULT);

    public CoreSettings {
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(genetics, "genetics");
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(effects, "effects");
        Objects.requireNonNull(rareTraits, "rareTraits");
        Objects.requireNonNull(crops, "crops");
        Objects.requireNonNull(soil, "soil");
        Objects.requireNonNull(mood, "mood");
    }
}
