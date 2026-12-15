package com.huskydreaming.husbandry.bukkit.config;

import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.genetics.GeneticsRules;
import com.huskydreaming.husbandry.core.service.crop.CropRules;
import com.huskydreaming.husbandry.core.service.effect.EffectRules;
import com.huskydreaming.husbandry.core.service.effect.RareTraitRules;
import com.huskydreaming.husbandry.core.service.mood.MoodRules;
import com.huskydreaming.husbandry.core.service.soil.SoilRules;
import java.time.Duration;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Reads {@value #FILE}: the chances behind breeding, what star grades, rare traits and soil do, and how animals' moods
 * change. A setting the file leaves out keeps the value Husbandry comes with.
 */
@UtilityClass
public class BalanceConfig {

    /** The file's name, in Husbandry's folder and in the plugin jar. */
    public static final String FILE = "balance.yml";

    private static final String BREEDING = "breeding";
    private static final String MUTATION_CHANCE = "mutation-chance";
    private static final String CLOSE_KIN_PENALTY = "close-kin-penalty";
    private static final String DISTANT_KIN_PENALTY = "distant-kin-penalty";
    private static final String FOUNDER_CARRIER_CHANCE = "founder-carrier-chance";

    private static final String ANIMALS = "animals";
    private static final String SIZES = "sizes";
    private static final String EXTRA_PRODUCE = "extra-produce";
    private static final String EGG_TIMES = "egg-times";
    private static final String BREEDING_COOLDOWNS = "breeding-cooldowns";
    private static final String DRY_MILK_CHANCES = "dry-milk-chances";
    private static final String EXTRA_MILK_CHANCES = "extra-milk-chances";

    private static final String RARE_TRAITS = "rare-traits";
    /** How often a rare trait does what it does, in the sections of the traits that have one. */
    private static final String CHANCE = "chance";
    private static final String GOLDEN_FLEECE = "golden-fleece";
    private static final String GOLD_NUGGETS = "gold-nuggets";
    private static final String DOUBLE_YOLK = "double-yolk";
    private static final String HATCH_CHANCE = "hatch-chance";
    private static final String CHICKS = "chicks";
    private static final String LUCKY_FOOT = "lucky-foot";
    private static final String TRUFFLE_SNOUT = "truffle-snout";
    private static final String DIG_INTERVAL_SECONDS = "dig-interval-seconds";
    private static final String DIG_CHANCE = "dig-chance";
    private static final String TREASURE_CHANCE = "treasure-chance";
    private static final String SURE_FOOT = "sure-foot";
    private static final String HORN_REGROWTH_MINUTES = "horn-regrowth-minutes";
    private static final String RICH_MILK = "rich-milk";
    private static final String NUTRITION = "nutrition";
    private static final String SATURATION = "saturation";

    private static final String CROPS = "crops";
    private static final String HARVESTS = "harvests";
    private static final String GROWTH_SPEEDS = "growth-speeds";

    private static final String SOIL = "soil";
    private static final String SAME_CROP_WEAR = "same-crop-wear";
    private static final String OTHER_CROP_WEAR = "other-crop-wear";
    private static final String RECOVERY_PER_DAY = "recovery-per-day";
    private static final String BONE_MEAL = "bone-meal";

    private static final String MOOD = "mood";
    private static final String CHECK_INTERVAL_SECONDS = "check-interval-seconds";
    private static final String CHANGE_PER_CHECK = "change-per-check";
    private static final String HOME_GROUND = "home-ground";
    private static final String OPEN_SKY = "open-sky";
    private static final String CROWDING_RADIUS = "crowding-radius";
    private static final String COMFORTABLE_NEIGHBOURS = "comfortable-neighbours";
    private static final String CROWDING = "crowding";
    private static final String FED_BY_HAND = "fed-by-hand";
    private static final String HURT = "hurt";
    private static final String YIELDS = "yields";
    private static final String BREEDING_CHANCES = "breeding-chances";

    /**
     * @param file   the file's settings
     * @param unread told the whole path of each setting in the file that Husbandry doesn't have, such as a misspelt
     *               one, which does nothing
     * @return the settings Husbandry comes with, with the file's in place of their own
     * @throws IllegalArgumentException if a setting can't work, such as a chance above 1, naming the setting
     */
    public static CoreSettings read(ConfigurationSection file, Consumer<String> unread) {
        var balance = new BalanceSection(file);
        var settings = CoreSettings.DEFAULT
                .withGenetics(breeding(balance.section(BREEDING)))
                .withEffects(animals(balance.section(ANIMALS)))
                .withRareTraits(rareTraits(balance.section(RARE_TRAITS)))
                .withCrops(crops(balance.section(CROPS)))
                .withSoil(soil(balance.section(SOIL)))
                .withMood(mood(balance.section(MOOD)));
        balance.unread().forEach(unread);
        return settings;
    }

    private static GeneticsRules breeding(BalanceSection section) {
        var rules = GeneticsRules.DEFAULT;
        rules = section.number(rules, MUTATION_CHANCE, GeneticsRules::withMutationChance);
        rules = section.number(rules, CLOSE_KIN_PENALTY, GeneticsRules::withCloseKinPenalty);
        rules = section.number(rules, DISTANT_KIN_PENALTY, GeneticsRules::withDistantKinPenalty);
        rules = section.number(rules, FOUNDER_CARRIER_CHANCE, GeneticsRules::withFounderCarrierChance);
        return rules;
    }

    private static EffectRules animals(BalanceSection section) {
        var rules = EffectRules.DEFAULT;
        rules = section.numbers(rules, SIZES, EffectRules::withSizes);
        rules = section.wholeNumbers(rules, EXTRA_PRODUCE, EffectRules::withExtraProduce);
        rules = section.numbers(rules, EGG_TIMES, EffectRules::withEggTimes);
        rules = section.numbers(rules, BREEDING_COOLDOWNS, EffectRules::withBreedingCooldowns);
        rules = section.numbers(rules, DRY_MILK_CHANCES, EffectRules::withDryMilkChances);
        rules = section.numbers(rules, EXTRA_MILK_CHANCES, EffectRules::withExtraMilkChances);
        return rules;
    }

    private static RareTraitRules rareTraits(BalanceSection section) {
        var rules = RareTraitRules.DEFAULT;
        var fleece = section.section(GOLDEN_FLEECE);
        rules = fleece.number(rules, CHANCE, RareTraitRules::withGoldenFleeceChance);
        rules = fleece.wholeNumber(rules, GOLD_NUGGETS, RareTraitRules::withGoldNuggets);
        var yolk = section.section(DOUBLE_YOLK);
        rules = yolk.number(rules, CHANCE, RareTraitRules::withDoubleYolkChance);
        rules = yolk.number(rules, HATCH_CHANCE, RareTraitRules::withHatchChance);
        rules = yolk.wholeNumber(rules, CHICKS, RareTraitRules::withChicks);
        rules = section.section(LUCKY_FOOT).number(rules, CHANCE, RareTraitRules::withLuckyFootChance);
        var snout = section.section(TRUFFLE_SNOUT);
        rules = snout.wholeNumber(rules, DIG_INTERVAL_SECONDS,
                (changed, seconds) -> changed.withDigInterval(Duration.ofSeconds(seconds)));
        rules = snout.number(rules, DIG_CHANCE, RareTraitRules::withDigChance);
        rules = snout.number(rules, TREASURE_CHANCE, RareTraitRules::withTreasureChance);
        rules = section.section(SURE_FOOT).wholeNumber(rules, HORN_REGROWTH_MINUTES,
                (changed, minutes) -> changed.withHornRegrowth(Duration.ofMinutes(minutes)));
        var milk = section.section(RICH_MILK);
        rules = milk.wholeNumber(rules, NUTRITION, RareTraitRules::withRichMilkNutrition);
        rules = milk.number(rules, SATURATION, (changed, saturation) -> changed.withRichMilkSaturation(
                saturation.floatValue()));
        return rules;
    }

    private static CropRules crops(BalanceSection section) {
        var rules = CropRules.DEFAULT;
        rules = section.numbers(rules, HARVESTS, CropRules::withHarvests);
        rules = section.numbers(rules, GROWTH_SPEEDS, CropRules::withGrowthSpeeds);
        return rules;
    }

    private static SoilRules soil(BalanceSection section) {
        var rules = SoilRules.DEFAULT;
        rules = section.wholeNumber(rules, SAME_CROP_WEAR, SoilRules::withSameCropWear);
        rules = section.wholeNumber(rules, OTHER_CROP_WEAR, SoilRules::withOtherCropWear);
        rules = section.wholeNumber(rules, RECOVERY_PER_DAY, SoilRules::withRecoveryPerDay);
        rules = section.wholeNumber(rules, BONE_MEAL, SoilRules::withBoneMeal);
        rules = section.numbers(rules, HARVESTS, SoilRules::withHarvests);
        return rules;
    }

    private static MoodRules mood(BalanceSection section) {
        var rules = MoodRules.DEFAULT;
        rules = section.wholeNumber(rules, CHECK_INTERVAL_SECONDS,
                (changed, seconds) -> changed.withCheckInterval(Duration.ofSeconds(seconds)));
        rules = section.wholeNumber(rules, CHANGE_PER_CHECK, MoodRules::withChangePerCheck);
        rules = section.wholeNumber(rules, HOME_GROUND, MoodRules::withHomeGround);
        rules = section.wholeNumber(rules, OPEN_SKY, MoodRules::withOpenSky);
        rules = section.wholeNumber(rules, CROWDING_RADIUS, MoodRules::withCrowdingRadius);
        rules = section.wholeNumber(rules, COMFORTABLE_NEIGHBOURS, MoodRules::withComfortableNeighbours);
        rules = section.wholeNumber(rules, CROWDING, MoodRules::withCrowding);
        rules = section.wholeNumber(rules, FED_BY_HAND, MoodRules::withFedByHand);
        rules = section.wholeNumber(rules, HURT, MoodRules::withHurt);
        rules = section.numbers(rules, YIELDS, MoodRules::withYields);
        rules = section.numbers(rules, BREEDING_CHANCES, MoodRules::withBreedingChances);
        return rules;
    }
}
