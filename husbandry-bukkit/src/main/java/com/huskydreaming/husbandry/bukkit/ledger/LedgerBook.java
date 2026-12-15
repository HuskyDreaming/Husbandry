package com.huskydreaming.husbandry.bukkit.ledger;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.bukkit.crop.CropType;
import com.huskydreaming.husbandry.bukkit.text.GameIds;
import com.huskydreaming.husbandry.bukkit.text.Stars;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import com.huskydreaming.husbandry.core.service.ledger.AnimalPage;
import com.huskydreaming.husbandry.core.service.ledger.CropPage;
import com.huskydreaming.husbandry.core.service.ledger.Parent;
import com.huskydreaming.husbandry.core.service.ledger.SoilPage;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesIds;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.bukkit.Material;
import org.jspecify.annotations.Nullable;

/**
 * Draws an animal's, a crop's or farmland's page the way players see it: star grades and plain facts, never genes.
 * Its words come from the language files, in the reader's own language. An animal's, in English:
 *
 * <pre>
 * Bramble ♀
 * Sheep · Generation 3
 *
 * Size ★★★★☆
 * Wool ★★★☆☆
 * Fertility ★★★★★
 * Mood Content
 *
 * Mother Daisy
 * Father Old Tom (died)
 *
 * ✦ Carries a hidden trait
 * </pre>
 *
 * <p>A crop's:
 *
 * <pre>
 * Wheat Crops
 *
 * Yield ★★★★☆
 * Growth ★★☆☆☆
 *
 * Soil ★★★☆☆
 * Last crop Carrot
 * </pre>
 *
 * <p>And bare farmland's, which ends with how to look after soil.
 */
@UtilityClass
public class LedgerBook {

    /** Players never see the title or author of a book opened for them, so these aren't translated. */
    private static final Component TITLE = Component.text("Farmer's Ledger");
    private static final Component AUTHOR = Component.text("Husbandry");

    /** The game's own key for each species' name, ahead of the species' id. */
    private static final String GAME_SPECIES_NAME = "entity.minecraft.";
    /** The game's own key for each crop's name, ahead of the crop's id. */
    private static final String GAME_BLOCK_NAME = "block.minecraft.";
    /** The start of the game's own translation key for an item's name. */
    private static final String GAME_ITEM_NAME = "item.minecraft.";

    public static Book render(AnimalPage page) {
        var text = Component.text()
                .append(title(page)).appendNewline()
                .append(age(page)).appendNewline()
                .appendNewline();
        for (var trait : Species.TRAITS) {
            text.append(Text.of(traitKey(trait, page.species())))
                    .append(Component.space())
                    .append(Stars.onPage(page.grade(trait)))
                    .appendNewline();
        }
        text.append(Text.of(TextKeys.PAGE_MOOD,
                        Argument.component(TextKeys.TAG_MOOD, Text.of(TextKeys.mood(page.mood())))))
                .appendNewline()
                .appendNewline();
        if (page.founder()) {
            text.append(Text.of(TextKeys.PAGE_PARENTS_UNKNOWN));
        } else {
            text.append(parent(TextKeys.PAGE_MOTHER, page.mother())).appendNewline()
                    .append(parent(TextKeys.PAGE_FATHER, page.father()));
        }
        var rareTrait = rareTrait(page);
        if (rareTrait != null) {
            text.appendNewline().appendNewline().append(rareTrait);
        }
        return book(text.build());
    }

    public static Book render(CropPage page) {
        var name = Component.translatable(GAME_BLOCK_NAME + page.crop());
        var text = Component.text()
                .append(Text.of(TextKeys.CROP_TITLE, Argument.component(TextKeys.TAG_CROP, name))).appendNewline()
                .appendNewline();
        if (page.knownStrain()) {
            for (var trait : CropStrain.TRAITS) {
                text.append(Text.of(TextKeys.trait(trait)))
                        .append(Component.space())
                        .append(Stars.onPage(page.grade(trait)))
                        .appendNewline();
            }
        } else {
            text.append(Text.of(TextKeys.CROP_NO_STRAIN)).appendNewline()
                    .appendNewline()
                    .append(Text.of(TextKeys.CROP_NO_STRAIN_HELP)).appendNewline();
        }
        return book(text.appendNewline().append(soil(page.soil())).build());
    }

    /** Bare farmland's page: its soil, and how to look after it. */
    public static Book render(SoilPage page) {
        var name = Component.translatable(GAME_BLOCK_NAME + GameIds.of(Material.FARMLAND));
        return book(Component.text()
                .append(Text.of(TextKeys.SOIL_TITLE, Argument.component(TextKeys.TAG_BLOCK, name))).appendNewline()
                .appendNewline()
                .append(soil(page)).appendNewline()
                .append(Text.of(TextKeys.SOIL_HELP))
                .build());
    }

    /** The soil's stars, then the crop last harvested there, if any. */
    private static Component soil(SoilPage soil) {
        var text = Component.text()
                .append(Text.of(TextKeys.SOIL_STARS))
                .append(Component.space())
                .append(Stars.onPage(soil.grade()))
                .appendNewline();
        soil.findLastCrop().ifPresent(crop -> text
                .append(Text.of(TextKeys.SOIL_LAST_CROP, Argument.component(TextKeys.TAG_CROP, harvestName(crop))))
                .appendNewline());
        return text.build();
    }

    /** What a crop gives, such as Wheat or Carrot, which names it better than its block, Wheat Crops or Carrots. */
    private static Component harvestName(String crop) {
        return CropType.ofId(crop)
                .map(type -> Component.translatable(GAME_ITEM_NAME + GameIds.of(type.harvest())))
                .orElseGet(() -> Component.translatable(GAME_BLOCK_NAME + crop));
    }

    private static Book book(Component page) {
        return Book.builder().title(TITLE).author(AUTHOR).addPage(page).build();
    }

    /** The animal's name, or its species if it has none, and its sex. */
    private static Component title(AnimalPage page) {
        // A name is the player's own text, so it goes in as it is and is never read for tags.
        var name = page.name() == null ? speciesName(page.species()) : Component.text(page.name());
        return Text.of(TextKeys.PAGE_TITLE,
                Argument.component(TextKeys.TAG_NAME, name),
                Argument.component(TextKeys.TAG_SEX, Text.of(TextKeys.sex(page.sex()))));
    }

    /** Whether it is a founder or which generation, after its species if the title shows its name instead. */
    private static Component age(AnimalPage page) {
        var age = page.founder()
                ? Text.of(TextKeys.PAGE_FOUNDER)
                : Text.of(TextKeys.PAGE_GENERATION, Argument.numeric(TextKeys.TAG_GENERATION, page.generation()));
        if (page.name() == null) {
            return age;
        }
        return Text.of(TextKeys.PAGE_NAMED_AGE,
                Argument.component(TextKeys.TAG_SPECIES, speciesName(page.species())),
                Argument.component(TextKeys.TAG_AGE, age));
    }

    /** The species' name in the reader's own language, as the game itself names it. */
    private static Component speciesName(String species) {
        return Component.translatable(GAME_SPECIES_NAME + species);
    }

    /** Yield is named after what the species gives. */
    private static String traitKey(Trait trait, String species) {
        return switch (trait) {
            case SIZE, FERTILITY, GROWTH -> TextKeys.trait(trait);
            case YIELD -> switch (species) {
                case SpeciesIds.SHEEP -> TextKeys.TRAIT_WOOL;
                case SpeciesIds.COW, SpeciesIds.GOAT -> TextKeys.TRAIT_MILK;
                case SpeciesIds.CHICKEN -> TextKeys.TRAIT_EGGS;
                case SpeciesIds.PIG, SpeciesIds.RABBIT -> TextKeys.TRAIT_MEAT;
                default -> TextKeys.trait(trait);
            };
        };
    }

    /** @param role the key of the line for a mother or a father */
    private static Component parent(String role, @Nullable Parent parent) {
        var name = parent == null || parent.name() == null
                ? Text.of(TextKeys.PAGE_UNNAMED_PARENT)
                : Component.text(parent.name());
        if (parent != null && !parent.alive()) {
            name = Text.of(TextKeys.PAGE_DIED, Argument.component(TextKeys.TAG_NAME, name));
        }
        return Text.of(role, Argument.component(TextKeys.TAG_NAME, name));
    }

    /** Hints at a carried rare trait without naming it, and names one that shows. */
    private static @Nullable Component rareTrait(AnimalPage page) {
        return switch (page.rareTraitState()) {
            case NONE -> null;
            case CARRIED -> Text.of(TextKeys.PAGE_HIDDEN_TRAIT);
            case SHOWN -> Text.of(TextKeys.PAGE_RARE_TRAIT,
                    Argument.component(TextKeys.TAG_TRAIT, Text.of(TextKeys.rareTrait(page.rareTrait()))));
        };
    }
}
