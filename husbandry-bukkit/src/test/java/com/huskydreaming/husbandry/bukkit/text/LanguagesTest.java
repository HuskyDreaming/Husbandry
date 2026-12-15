package com.huskydreaming.husbandry.bukkit.text;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.mood.Feeling;
import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesCatalog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.translation.GlobalTranslator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.helpers.NOPLogger;

class LanguagesTest {

    private static final Locale GERMAN = Locale.GERMANY;
    private static final Locale FRENCH = Locale.FRANCE;

    @TempDir
    private Path folder;

    private final List<Languages> started = new ArrayList<>();

    @AfterEach
    void tearDown() {
        started.forEach(Languages::close);
    }

    @Test
    void englishHasWordsForEverySpeciesRareTraitAndMood() {
        start(Languages.english());
        var missing = new ArrayList<String>();
        for (var species : SpeciesCatalog.DEFAULT.all()) {
            for (var sex : Sex.values()) {
                check("breeding.same-sex." + species.id() + "." + sex.id(), missing);
            }
            check("rare-traits." + species.rareTrait(), missing);
        }
        check("milking.male.cow", missing);
        check("milking.male.goat", missing);
        for (var feeling : Feeling.values()) {
            check(TextKeys.mood(feeling), missing);
        }
        check(TextKeys.PAGE_MOOD, missing);
        check(TextKeys.BREEDING_TOO_UNHAPPY, missing);

        assertThat(missing).isEmpty();
    }

    @Test
    void aPlayerSeesTheirOwnLanguageAndEnglishWhereItHasNoWords() throws IOException {
        write("de_de", """
                milking:
                  dry: "Diesmal keine Milch."
                """);

        load("en_us", true);

        assertThat(TestText.in(GERMAN, Text.of("milking.dry"))).isEqualTo("Diesmal keine Milch.");
        assertThat(TestText.in(Locale.of("de", "AT"), Text.of("milking.dry"))).isEqualTo("Diesmal keine Milch.");
        assertThat(TestText.in(GERMAN, Text.of("milking.extra-bucket"))).isEqualTo("An extra bucket of milk!");
        assertThat(TestText.english(Text.of("milking.dry"))).isEqualTo("No milk this time.");
    }

    @Test
    void aLanguageForSeveralCountriesPrefersItsHomeCountrysFile() throws IOException {
        write("pt_br", "milking:\n  dry: \"Sem leite desta vez.\"\n");
        write("pt_pt", "milking:\n  dry: \"Desta vez não há leite.\"\n");
        write("es_mx", "milking:\n  dry: \"Esta vez no hay leche.\"\n");

        load("en_us", true);

        assertThat(TestText.in(Locale.of("pt", "AO"), Text.of("milking.dry"))).isEqualTo("Desta vez não há leite.");
        assertThat(TestText.in(Locale.of("pt", "BR"), Text.of("milking.dry"))).isEqualTo("Sem leite desta vez.");
        assertThat(TestText.in(Locale.of("es", "ES"), Text.of("milking.dry"))).isEqualTo("Esta vez no hay leche.");
        assertThat(TestText.in(Locale.UK, Text.of("milking.dry"))).isEqualTo("No milk this time.");
    }

    @Test
    void playersWhoseLanguageHasNoFileSeeTheServersLanguage() throws IOException {
        write("de_de", """
                milking:
                  dry: "Diesmal keine Milch."
                """);

        load("de_de", true);

        assertThat(TestText.in(FRENCH, Text.of("milking.dry"))).isEqualTo("Diesmal keine Milch.");
        assertThat(TestText.in(FRENCH, Text.of("milking.extra-bucket"))).isEqualTo("An extra bucket of milk!");
    }

    @Test
    void theServerOwnersEnglishTakesThePlaceOfHusbandrys() throws IOException {
        write("en_us", """
                milking:
                  dry: "The udder is empty."
                """);

        load("en_us", true);

        assertThat(TestText.english(Text.of("milking.dry"))).isEqualTo("The udder is empty.");
        assertThat(TestText.english(Text.of("milking.extra-bucket"))).isEqualTo("An extra bucket of milk!");
    }

    @Test
    void withoutPlayerLanguagesEveryoneSeesTheServersLanguage() throws IOException {
        write("de_de", """
                milking:
                  dry: "Diesmal keine Milch."
                """);
        write("fr_fr", """
                milking:
                  dry: "Pas de lait cette fois."
                """);

        load("de_de", false);

        assertThat(TestText.in(FRENCH, Text.of("milking.dry"))).isEqualTo("Diesmal keine Milch.");
        assertThat(TestText.english(Text.of("milking.dry"))).isEqualTo("Diesmal keine Milch.");
    }

    @Test
    void aServerLanguageWithNoFileIsEnglish() {
        load("fr_fr", true);

        assertThat(TestText.in(FRENCH, Text.of("milking.dry"))).isEqualTo("No milk this time.");
    }

    @Test
    void aFileThatCantBeReadIsLeftOut() throws IOException {
        write("de_de", "milking: [");
        write("notes", "milking:\n  dry: \"Not a language\"\n");

        load("de_de", true);

        assertThat(TestText.in(GERMAN, Text.of("milking.dry"))).isEqualTo("No milk this time.");
    }

    @Test
    void closingStopsTheTranslations() {
        var languages = Languages.english();
        var dry = (TranslatableComponent) Text.of("milking.dry");

        languages.close();

        assertThat(GlobalTranslator.translator().translate(dry, Locale.US)).isNull();
    }

    private void load(String serverLanguage, boolean playerLanguages) {
        start(Languages.load(folder, serverLanguage, playerLanguages, NOPLogger.NOP_LOGGER));
    }

    private void start(Languages languages) {
        started.add(languages);
    }

    private void write(String code, String yaml) throws IOException {
        Files.writeString(folder.resolve(code + ".yml"), yaml);
    }

    private static void check(String key, List<String> missing) {
        var text = (TranslatableComponent) Text.of(key);
        if (GlobalTranslator.translator().translate(text, Locale.US) == null) {
            missing.add(key);
        }
    }
}
