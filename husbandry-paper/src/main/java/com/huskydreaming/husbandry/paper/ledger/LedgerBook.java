package com.huskydreaming.husbandry.paper.ledger;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.core.service.ledger.AnimalPage;
import com.huskydreaming.husbandry.core.service.ledger.Parent;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesIds;
import com.huskydreaming.husbandry.paper.text.Text;
import com.huskydreaming.husbandry.paper.text.TextKeys;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.jspecify.annotations.Nullable;

/**
 * Draws an animal's page the way players see it: star grades and plain facts, never genes. Its words come from the
 * language files, in the reader's own language. In English:
 *
 * <pre>
 * Bramble ♀
 * Sheep · Generation 3
 *
 * Size ★★★★☆
 * Wool ★★★☆☆
 * Fertility ★★★★★
 *
 * Mother Daisy
 * Father Old Tom (died)
 *
 * ✦ Carries a hidden trait
 * </pre>
 */
@UtilityClass
public class LedgerBook {

    /** Players never see the title or author of a book opened for them, so these aren't translated. */
    private static final Component TITLE = Component.text("Farmer's Ledger");
    private static final Component AUTHOR = Component.text("Husbandry");

    /** The game's own key for each species' name, ahead of the species' id. */
    private static final String GAME_SPECIES_NAME = "entity.minecraft.";
    private static final String STAR = "★";
    private static final String NO_STAR = "☆";

    /** A darker gold than Minecraft's, which is hard to read on a book's pale page. */
    private static final TextColor STAR_COLOR = TextColor.color(0xB07800);
    private static final TextColor NO_STAR_COLOR = NamedTextColor.GRAY;

    public static Book render(AnimalPage page) {
        var text = Component.text()
                .append(title(page)).appendNewline()
                .append(age(page)).appendNewline()
                .appendNewline();
        for (var trait : Species.TRAITS) {
            text.append(Text.of(traitKey(trait, page.species())))
                    .append(Component.space())
                    .append(stars(page.grade(trait)))
                    .appendNewline();
        }
        text.appendNewline();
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
        return Book.builder().title(TITLE).author(AUTHOR).addPage(text.build()).build();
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
            case SIZE -> TextKeys.TRAIT_SIZE;
            case YIELD -> switch (species) {
                case SpeciesIds.SHEEP -> TextKeys.TRAIT_WOOL;
                case SpeciesIds.COW, SpeciesIds.GOAT -> TextKeys.TRAIT_MILK;
                case SpeciesIds.CHICKEN -> TextKeys.TRAIT_EGGS;
                case SpeciesIds.PIG, SpeciesIds.RABBIT -> TextKeys.TRAIT_MEAT;
                default -> TextKeys.TRAIT_YIELD;
            };
            case FERTILITY -> TextKeys.TRAIT_FERTILITY;
            case GROWTH -> TextKeys.TRAIT_GROWTH;
        };
    }

    private static Component stars(int grade) {
        var filled = Math.clamp(grade, 0, GenePair.MAX_GRADE);
        return Component.text()
                .append(Component.text(STAR.repeat(filled), STAR_COLOR))
                .append(Component.text(NO_STAR.repeat(GenePair.MAX_GRADE - filled), NO_STAR_COLOR))
                .build();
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
