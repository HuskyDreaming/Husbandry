package com.huskydreaming.husbandry.bukkit.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.mood.Feeling;
import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.bukkit.text.Languages;
import com.huskydreaming.husbandry.core.service.ledger.AnimalPage;
import com.huskydreaming.husbandry.core.service.ledger.CropPage;
import com.huskydreaming.husbandry.core.service.ledger.Parent;
import com.huskydreaming.husbandry.core.service.ledger.RareTraitState;
import com.huskydreaming.husbandry.core.service.ledger.SoilPage;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LedgerBookTest {

    private static final String SOIL_HELP =
            "Harvests wear soil out, faster when the same crop is grown again. Rest and bone meal bring it back.";

    private Languages languages;

    @BeforeEach
    void setUp() {
        languages = Languages.english();
    }

    @AfterEach
    void tearDown() {
        languages.close();
    }

    private static final Map<Trait, Integer> GRADES = Map.of(Trait.SIZE, 4, Trait.YIELD, 3, Trait.FERTILITY, 5);

    @Test
    void aBredAnimalsPageShowsItsStarsAndParents() {
        var page = new AnimalPage(Samples.BRAMBLE, "Bramble", "sheep", Sex.FEMALE, 2, GRADES, Feeling.CONTENT,
                new Parent(Samples.DAISY, "Daisy", true), new Parent(Samples.OLD_TOM, "Old Tom", false),
                "golden_fleece", RareTraitState.CARRIED);

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Bramble ♀
                Sheep · Generation 2

                Size ★★★★☆
                Wool ★★★☆☆
                Fertility ★★★★★
                Mood Content

                Mother Daisy
                Father Old Tom (died)

                ✦ Carries a hidden trait""");
    }

    @Test
    void anUnnamedFounderIsCalledByItsSpecies() {
        var page = new AnimalPage(UUID.randomUUID(), null, "cow", Sex.MALE, 0, GRADES, Feeling.CALM, null, null,
                "rich_milk", RareTraitState.SHOWN);

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Cow ♂
                Founder

                Size ★★★★☆
                Milk ★★★☆☆
                Fertility ★★★★★
                Mood Calm

                Parents unknown

                ✦ Rich milk""");
    }

    @Test
    void unnamedParentsAndNoRareTrait() {
        var page = new AnimalPage(UUID.randomUUID(), "Cluck", "chicken", Sex.FEMALE, 1, Map.of(Trait.SIZE, 1),
                Feeling.MISERABLE, new Parent(UUID.randomUUID(), null, true), new Parent(UUID.randomUUID(), null, false),
                "double_yolk", RareTraitState.NONE);

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Cluck ♀
                Chicken · Generation 1

                Size ★☆☆☆☆
                Eggs ☆☆☆☆☆
                Fertility ☆☆☆☆☆
                Mood Miserable

                Mother unnamed
                Father unnamed (died)""");
    }

    @Test
    void theBookIsTheFarmersLedger() {
        var page = new AnimalPage(UUID.randomUUID(), null, "pig", Sex.MALE, 0, GRADES, Feeling.CALM, null, null,
                "truffle_snout", RareTraitState.NONE);

        var book = LedgerBook.render(page);

        assertThat(PlainTextComponentSerializer.plainText().serialize(book.title())).isEqualTo("Farmer's Ledger");
        assertThat(book.pages()).hasSize(1);
        assertThat(text(book)).contains("Meat ★★★☆☆");
    }

    @Test
    void aNameIsShownAsThePlayerWroteItAndNeverReadForColors() {
        var page = new AnimalPage(UUID.randomUUID(), "<red>Bob</red>", "sheep", Sex.MALE, 0, GRADES, Feeling.CALM,
                null, null, "golden_fleece", RareTraitState.NONE);

        assertThat(text(LedgerBook.render(page))).startsWith("<red>Bob</red> ♂\nSheep · Founder");
    }

    @Test
    void theWordsKeepTheColorsTheLanguageFileGivesThem() {
        var page = new AnimalPage(UUID.randomUUID(), null, "sheep", Sex.FEMALE, 0, GRADES, Feeling.HAPPY, null, null,
                "golden_fleece", RareTraitState.CARRIED);

        var rendered = GlobalTranslator.render(LedgerBook.render(page).pages().getFirst(), Locale.US);

        assertThat(MiniMessage.miniMessage().serialize(rendered))
                .contains("<#A8326E>♀", "<dark_gray>Founder", "<#2E7D32>Happy", "<dark_purple>✦ Carries a hidden trait");
    }

    @Test
    void aCropsPageShowsItsStrainsStars() {
        var page = new CropPage("wheat", Map.of(Trait.YIELD, 4, Trait.GROWTH, 2), new SoilPage(3, "carrots"));

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Wheat Crops

                Yield ★★★★☆
                Growth ★★☆☆☆

                Soil ★★★☆☆
                Last crop Carrot
                """);
    }

    @Test
    void aCropWithoutAStrainSaysSo() {
        var page = new CropPage("carrots", Map.of(), new SoilPage(5, null));

        assertThat(text(LedgerBook.render(page))).isEqualTo("""
                Carrots

                No known strain

                Its seeds will be ordinary. Crops you plant yourself have a strain of their own.

                Soil ★★★★★
                """);
    }

    @Test
    void farmlandsPageShowsItsSoilAndHowToLookAfterIt() {
        var page = new SoilPage(2, "wheat");

        assertThat(text(LedgerBook.render(page))).isEqualTo("Farmland\n\nSoil ★★☆☆☆\nLast crop Wheat\n\n" + SOIL_HELP);
    }

    @Test
    void aLastCropHusbandryDoesntKnowIsNamedByItsBlock() {
        assertThat(text(LedgerBook.render(new SoilPage(2, "melon_stem")))).contains("Last crop Melon Stem");
    }

    private static String text(Book book) {
        return TestText.english(book.pages().getFirst());
    }
}
