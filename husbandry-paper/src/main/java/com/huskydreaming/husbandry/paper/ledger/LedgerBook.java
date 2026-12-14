package com.huskydreaming.husbandry.paper.ledger;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.core.service.ledger.AnimalPage;
import com.huskydreaming.husbandry.core.service.ledger.Parent;
import com.huskydreaming.husbandry.paper.text.Text;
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

    /** A darker gold than Minecraft's, which is hard to read on a book's pale page. */
    private static final TextColor STAR = TextColor.color(0xB07800);
    private static final TextColor NO_STAR = NamedTextColor.GRAY;

    public static Book render(AnimalPage page) {
        var text = Component.text()
                .append(title(page)).appendNewline()
                .append(age(page)).appendNewline()
                .appendNewline();
        for (var trait : Species.TRAITS) {
            text.append(Text.of("ledger.page.traits." + traitKey(trait, page.species())))
                    .append(Component.space())
                    .append(stars(page.grade(trait)))
                    .appendNewline();
        }
        text.appendNewline();
        if (page.founder()) {
            text.append(Text.of("ledger.page.parents-unknown"));
        } else {
            text.append(parent("mother", page.mother())).appendNewline()
                    .append(parent("father", page.father()));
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
        return Text.of("ledger.page.title",
                Argument.component("name", name),
                Argument.component("sex", Text.of("ledger.page." + page.sex().id())));
    }

    /** Whether it is a founder or which generation, after its species if the title shows its name instead. */
    private static Component age(AnimalPage page) {
        var age = page.founder()
                ? Text.of("ledger.page.founder")
                : Text.of("ledger.page.generation", Argument.numeric("generation", page.generation()));
        if (page.name() == null) {
            return age;
        }
        return Text.of("ledger.page.named-age",
                Argument.component("species", speciesName(page.species())),
                Argument.component("age", age));
    }

    /** The species' name in the reader's own language, as the game itself names it. */
    private static Component speciesName(String species) {
        return Component.translatable("entity.minecraft." + species);
    }

    /** Yield is named after what the species gives. */
    private static String traitKey(Trait trait, String species) {
        return switch (trait) {
            case SIZE -> "size";
            case YIELD -> switch (species) {
                case "sheep" -> "wool";
                case "cow", "goat" -> "milk";
                case "chicken" -> "eggs";
                case "pig", "rabbit" -> "meat";
                default -> "yield";
            };
            case FERTILITY -> "fertility";
            case GROWTH -> "growth";
        };
    }

    private static Component stars(int grade) {
        var filled = Math.clamp(grade, 0, GenePair.MAX_GRADE);
        return Component.text()
                .append(Component.text("★".repeat(filled), STAR))
                .append(Component.text("☆".repeat(GenePair.MAX_GRADE - filled), NO_STAR))
                .build();
    }

    /** @param role mother or father */
    private static Component parent(String role, @Nullable Parent parent) {
        var name = parent == null || parent.name() == null
                ? Text.of("ledger.page.unnamed-parent")
                : Component.text(parent.name());
        if (parent != null && !parent.alive()) {
            name = Text.of("ledger.page.died", Argument.component("name", name));
        }
        return Text.of("ledger.page." + role, Argument.component("name", name));
    }

    /** Hints at a carried rare trait without naming it, and names one that shows. */
    private static @Nullable Component rareTrait(AnimalPage page) {
        return switch (page.rareTraitState()) {
            case NONE -> null;
            case CARRIED -> Text.of("ledger.page.hidden-trait");
            case SHOWN -> Text.of("ledger.page.rare-trait",
                    Argument.component("trait", Text.of("rare-traits." + page.rareTrait())));
        };
    }
}
