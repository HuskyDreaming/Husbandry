package com.huskydreaming.husbandry.core.service.crop;

import com.huskydreaming.husbandry.core.service.effect.PerGrade;
import java.util.List;
import lombok.With;

/**
 * What a crop's star grades do in the world. Every list has one entry per grade, 1 star first. At 3 stars a crop grows
 * and gives as in vanilla.
 *
 * @param harvests     how much a ripe crop gives, as a multiple of vanilla's: its wheat, carrots, potatoes or
 *                     beetroots, never fewer than 1 if vanilla gives any. Seeds that aren't also the harvest come as in
 *                     vanilla.
 * @param growthSpeeds how fast it grows, as a multiple of vanilla's speed
 */
@With
public record CropRules(List<Double> harvests, List<Double> growthSpeeds) {

    /** A 5 star crop gives half as much again as vanilla and grows half as fast again; a 1 star crop is clearly poor. */
    public static final CropRules DEFAULT = new CropRules(
            List.of(0.6, 0.8, 1.0, 1.25, 1.5),
            List.of(0.5, 0.75, 1.0, 1.25, 1.5));

    public CropRules {
        harvests = PerGrade.positive(harvests, "harvests");
        growthSpeeds = PerGrade.positive(growthSpeeds, "growthSpeeds");
    }

    public double harvest(int grade) {
        return PerGrade.get(harvests, grade);
    }

    public double growthSpeed(int grade) {
        return PerGrade.get(growthSpeeds, grade);
    }
}
