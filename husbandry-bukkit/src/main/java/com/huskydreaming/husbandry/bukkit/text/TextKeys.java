package com.huskydreaming.husbandry.bukkit.text;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.mood.Feeling;
import lombok.experimental.UtilityClass;

/**
 * The keys of Husbandry's words in the language files, without {@link Text#PREFIX}, and the names of the tags in them
 * that Husbandry fills in. Every key here is in {@code lang/en_us.yml}.
 */
@UtilityClass
public class TextKeys {

    private static final String DOT = ".";

    private static final String LEDGER_ITEM = "ledger.item.";
    public static final String LEDGER_NAME = LEDGER_ITEM + "name";
    public static final String LEDGER_LORE = LEDGER_ITEM + "lore";

    private static final String PAGE = "ledger.page.";
    public static final String PAGE_TITLE = PAGE + "title";
    public static final String PAGE_FOUNDER = PAGE + "founder";
    public static final String PAGE_GENERATION = PAGE + "generation";
    public static final String PAGE_NAMED_AGE = PAGE + "named-age";
    public static final String PAGE_PARENTS_UNKNOWN = PAGE + "parents-unknown";
    public static final String PAGE_MOTHER = PAGE + "mother";
    public static final String PAGE_FATHER = PAGE + "father";
    public static final String PAGE_UNNAMED_PARENT = PAGE + "unnamed-parent";
    public static final String PAGE_DIED = PAGE + "died";
    public static final String PAGE_HIDDEN_TRAIT = PAGE + "hidden-trait";
    public static final String PAGE_RARE_TRAIT = PAGE + "rare-trait";
    public static final String PAGE_MOOD = PAGE + "mood";
    private static final String MOODS = PAGE + "moods.";

    private static final String TRAITS = PAGE + "traits.";
    public static final String TRAIT_SIZE = TRAITS + "size";
    public static final String TRAIT_WOOL = TRAITS + "wool";
    public static final String TRAIT_MILK = TRAITS + "milk";
    public static final String TRAIT_EGGS = TRAITS + "eggs";
    public static final String TRAIT_MEAT = TRAITS + "meat";
    public static final String TRAIT_YIELD = TRAITS + "yield";
    public static final String TRAIT_FERTILITY = TRAITS + "fertility";
    public static final String TRAIT_GROWTH = TRAITS + "growth";

    private static final String CROP = "ledger.crop.";
    public static final String CROP_TITLE = CROP + "title";
    public static final String CROP_NO_STRAIN = CROP + "no-strain";
    public static final String CROP_NO_STRAIN_HELP = CROP + "no-strain-help";

    private static final String SOIL = "ledger.soil.";
    public static final String SOIL_TITLE = SOIL + "title";
    public static final String SOIL_STARS = SOIL + "stars";
    public static final String SOIL_LAST_CROP = SOIL + "last-crop";
    public static final String SOIL_HELP = SOIL + "help";

    private static final String RARE_TRAITS = "rare-traits.";
    private static final String BREEDING = "breeding.";
    private static final String SAME_SEX = BREEDING + "same-sex.";
    public static final String BREEDING_TOO_UNHAPPY = BREEDING + "too-unhappy";

    private static final String MILKING = "milking.";
    public static final String MILKING_DRY = MILKING + "dry";
    public static final String MILKING_EXTRA_BUCKET = MILKING + "extra-bucket";
    private static final String MILKING_MALE = MILKING + "male.";

    private static final String ITEMS = "items.";
    public static final String RICH_MILK_NAME = ITEMS + "rich-milk.name";
    public static final String RICH_MILK_LORE = ITEMS + "rich-milk.lore";
    public static final String DOUBLE_YOLK_EGG_LORE = ITEMS + "double-yolk-egg.lore";

    /** The tag for a name: an animal's or a parent's. */
    public static final String TAG_NAME = "name";
    public static final String TAG_SEX = "sex";
    public static final String TAG_SPECIES = "species";
    public static final String TAG_AGE = "age";
    public static final String TAG_GENERATION = "generation";
    public static final String TAG_TRAIT = "trait";
    public static final String TAG_CROP = "crop";
    public static final String TAG_BLOCK = "block";
    public static final String TAG_MOOD = "mood";

    /** A trait's name in front of its stars. An animal's yield has a name of its own, after what its species gives. */
    public static String trait(Trait trait) {
        return switch (trait) {
            case SIZE -> TRAIT_SIZE;
            case YIELD -> TRAIT_YIELD;
            case FERTILITY -> TRAIT_FERTILITY;
            case GROWTH -> TRAIT_GROWTH;
        };
    }

    /** The symbol for a sex, on an animal's page. */
    public static String sex(Sex sex) {
        return PAGE + sex.id();
    }

    /** The word for how an animal feels, on its page. */
    public static String mood(Feeling feeling) {
        return MOODS + feeling.id();
    }

    /** A rare trait's name, by its id. */
    public static String rareTrait(String rareTrait) {
        return RARE_TRAITS + rareTrait;
    }

    /** Why two animals of this species, both of this sex, can't have young. */
    public static String sameSex(String species, Sex sex) {
        return SAME_SEX + species + DOT + sex.id();
    }

    /** Why a male of this species gives no milk. */
    public static String maleGivesNoMilk(String species) {
        return MILKING_MALE + species;
    }
}
