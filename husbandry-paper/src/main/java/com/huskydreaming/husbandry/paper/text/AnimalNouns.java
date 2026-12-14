package com.huskydreaming.husbandry.paper.text;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import lombok.experimental.UtilityClass;

/** What farmers call the females and males of each species, such as ewes and rams. */
@UtilityClass
public class AnimalNouns {

    /** The word for more than one animal of this species and sex, such as {@code rams}. */
    public static String plural(String species, Sex sex) {
        boolean female = sex == Sex.FEMALE;
        return switch (species) {
            case "cow" -> female ? "cows" : "bulls";
            case "sheep" -> female ? "ewes" : "rams";
            case "pig" -> female ? "sows" : "boars";
            case "chicken" -> female ? "hens" : "roosters";
            case "goat" -> female ? "nanny goats" : "billy goats";
            case "rabbit" -> female ? "does" : "bucks";
            default -> female ? "females" : "males";
        };
    }
}
