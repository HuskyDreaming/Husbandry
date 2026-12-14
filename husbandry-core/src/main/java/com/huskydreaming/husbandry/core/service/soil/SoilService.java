package com.huskydreaming.husbandry.core.service.soil;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.service.effect.PerGrade;
import com.huskydreaming.husbandry.core.storage.holder.SoilHolder;
import lombok.RequiredArgsConstructor;

/**
 * Looks after the soil of farmland: harvests wear it out, more so when the same crop is grown again, and it recovers
 * with time and bone meal. Worn soil gives smaller harvests.
 *
 * <p>Soil recovers without anything running: whenever it is read, it is brought up to date from the game time it was
 * last updated. So every method takes the farmland's world's game time, in ticks. Call it on the thread that owns the
 * farmland.
 */
@RequiredArgsConstructor
public final class SoilService {

    /** Each grade covers this much fertility: 1 star is 0 to 19, and 5 stars 80 to 100. */
    private static final int FERTILITY_PER_GRADE =
            (SoilPatch.MAX_FERTILITY - SoilPatch.MIN_FERTILITY) / PerGrade.GRADES;

    private final SoilRepository soils;
    private final SoilRules rules;

    /** The farmland's soil as it is now, having recovered since it was last updated. */
    public SoilPatch find(SoilHolder farmland, long now) {
        return recovered(soils.find(farmland), now);
    }

    /** The soil's star grade, from {@value GenePair#MIN_GRADE} to {@value GenePair#MAX_GRADE}. */
    public int grade(SoilPatch soil) {
        return Math.min(GenePair.MAX_GRADE,
                (soil.fertility() - SoilPatch.MIN_FERTILITY) / FERTILITY_PER_GRADE + GenePair.MIN_GRADE);
    }

    /**
     * A ripe crop harvested from this farmland: wears the soil out, more so if the crop is the same as the last one
     * harvested there.
     *
     * @param crop the crop's block type, such as {@code wheat}
     * @return how much of its harvest the crop gives, as a share of what it would give in fresh soil. It is the soil
     *         the crop grew in that counts, as it was before this harvest wore it.
     */
    public double harvest(SoilHolder farmland, String crop, long now) {
        var soil = find(farmland, now);
        boolean sameCrop = soil.findLastCrop().filter(crop::equals).isPresent();
        int wear = sameCrop ? rules.sameCropWear() : rules.otherCropWear();
        soils.save(farmland, soil.withFertility(Math.max(SoilPatch.MIN_FERTILITY, soil.fertility() - wear))
                .withLastCrop(crop));
        return rules.harvest(grade(soil));
    }

    /**
     * Bone meal spread on bare farmland, which enriches its soil.
     *
     * @return false, and the bone meal isn't used, if the soil is already as rich as it gets
     */
    public boolean enrich(SoilHolder farmland, long now) {
        var soil = find(farmland, now);
        if (soil.fertility() >= SoilPatch.MAX_FERTILITY) {
            return false;
        }
        soils.save(farmland,
                soil.withFertility(Math.min(SoilPatch.MAX_FERTILITY, soil.fertility() + rules.boneMeal())));
        return true;
    }

    /**
     * The soil with the fertility it has regained by now. It regains whole points only, and keeps the time towards the
     * next one. If the game time has gone back, as when a world is copied, it starts recovering again from now.
     */
    private SoilPatch recovered(SoilPatch soil, long now) {
        long elapsed = now - soil.updatedAt();
        if (elapsed < 0) {
            return soil.withUpdatedAt(now);
        }
        long points = elapsed / rules.ticksPerPoint();
        if (soil.fertility() + points >= SoilPatch.MAX_FERTILITY) {
            return soil.withFertility(SoilPatch.MAX_FERTILITY).withUpdatedAt(now);
        }
        return soil.withFertility(soil.fertility() + (int) points)
                .withUpdatedAt(soil.updatedAt() + points * rules.ticksPerPoint());
    }
}
