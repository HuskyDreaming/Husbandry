package com.huskydreaming.husbandry.core.service.mood;

/**
 * What an animal finds when it looks around itself, which its mood moves toward.
 *
 * @param homeGround whether it stands on the ground its kind lives on in the wild
 * @param openSky    whether it has open sky above it
 * @param neighbours how many other animals are within {@link MoodRules#crowdingRadius()} of it
 */
public record Surroundings(boolean homeGround, boolean openSky, int neighbours) {

    public Surroundings {
        if (neighbours < 0) {
            throw new IllegalArgumentException("An animal can't have " + neighbours + " neighbours");
        }
    }
}
