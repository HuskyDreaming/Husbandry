package com.huskydreaming.husbandry.paper.ledger;

import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Species;
import com.huskydreaming.husbandry.core.service.ledger.AnimalPage;
import com.huskydreaming.husbandry.core.service.ledger.Parent;
import java.util.Locale;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.jspecify.annotations.Nullable;

/**
 * Draws an animal's page the way players see it: star grades and plain facts, never genes.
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

    private static final Component TITLE = Component.text("Farmer's Ledger");
    private static final Component AUTHOR = Component.text("Husbandry");

    private static final TextColor FADED = NamedTextColor.DARK_GRAY;
    /** A darker gold than Minecraft's, which is hard to read on a book's pale page. */
    private static final TextColor STAR = TextColor.color(0xB07800);
    private static final TextColor NO_STAR = NamedTextColor.GRAY;
    private static final TextColor RARE = NamedTextColor.DARK_PURPLE;
    private static final TextColor FEMALE = TextColor.color(0xA8326E);
    private static final TextColor MALE = TextColor.color(0x2D5DA1);

    public static Book render(AnimalPage page) {
        var text = Component.text()
                .append(heading(page)).appendNewline()
                .append(subheading(page)).appendNewline()
                .appendNewline();
        for (var trait : Species.TRAITS) {
            text.append(Component.text(label(trait, page.species()) + " ")).append(stars(page.grade(trait)))
                    .appendNewline();
        }
        text.appendNewline();
        if (page.founder()) {
            text.append(Component.text("Parents unknown", FADED));
        } else {
            text.append(parent("Mother", page.mother())).appendNewline()
                    .append(parent("Father", page.father()));
        }
        var rareTrait = rareTrait(page);
        if (rareTrait != null) {
            text.appendNewline().appendNewline().append(rareTrait);
        }
        return Book.builder().title(TITLE).author(AUTHOR).addPage(text.build()).build();
    }

    private static Component heading(AnimalPage page) {
        var name = page.name() == null ? speciesName(page.species()) : Component.text(page.name());
        return Component.text()
                .append(name.decorate(TextDecoration.BOLD))
                .append(Component.text(" "))
                .append(sex(page.sex()))
                .build();
    }

    private static Component sex(Sex sex) {
        return switch (sex) {
            case FEMALE -> Component.text("♀", FEMALE);
            case MALE -> Component.text("♂", MALE);
        };
    }

    private static Component subheading(AnimalPage page) {
        var age = Component.text(page.founder() ? "Founder" : "Generation " + page.generation());
        var line = page.name() == null ? age : speciesName(page.species()).append(Component.text(" · ")).append(age);
        return line.color(FADED);
    }

    /** The species' name in the reader's own language, as the game itself names it. */
    private static Component speciesName(String species) {
        return Component.translatable("entity.minecraft." + species);
    }

    private static String label(Trait trait, String species) {
        return switch (trait) {
            case SIZE -> "Size";
            case YIELD -> switch (species) {
                case "sheep" -> "Wool";
                case "cow", "goat" -> "Milk";
                case "chicken" -> "Eggs";
                case "pig", "rabbit" -> "Meat";
                default -> "Yield";
            };
            case FERTILITY -> "Fertility";
            case GROWTH -> "Growth";
        };
    }

    private static Component stars(int grade) {
        var filled = Math.clamp(grade, 0, GenePair.MAX_GRADE);
        return Component.text()
                .append(Component.text("★".repeat(filled), STAR))
                .append(Component.text("☆".repeat(GenePair.MAX_GRADE - filled), NO_STAR))
                .build();
    }

    private static Component parent(String role, @Nullable Parent parent) {
        var line = Component.text().append(Component.text(role + " ", FADED));
        if (parent == null || parent.name() == null) {
            line.append(Component.text("unnamed", FADED, TextDecoration.ITALIC));
        } else {
            line.append(Component.text(parent.name()));
        }
        if (parent != null && !parent.alive()) {
            line.append(Component.text(" (died)", FADED));
        }
        return line.build();
    }

    /** Hints at a carried rare trait without naming it, and names one that shows. */
    private static @Nullable Component rareTrait(AnimalPage page) {
        return switch (page.rareTraitState()) {
            case NONE -> null;
            case CARRIED -> Component.text("✦ Carries a hidden trait", RARE);
            case SHOWN -> Component.text("✦ " + readable(page.rareTrait()), RARE);
        };
    }

    /** {@code golden_fleece} becomes {@code Golden fleece}. */
    private static String readable(String id) {
        var words = id.replace('_', ' ');
        return words.isEmpty() ? words : words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
    }
}
