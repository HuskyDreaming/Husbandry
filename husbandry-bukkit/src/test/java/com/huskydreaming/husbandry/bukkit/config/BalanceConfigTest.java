package com.huskydreaming.husbandry.bukkit.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.genetics.GeneticsRules;
import com.huskydreaming.husbandry.core.service.crop.CropRules;
import com.huskydreaming.husbandry.core.service.effect.EffectRules;
import com.huskydreaming.husbandry.core.service.effect.RareTraitRules;
import com.huskydreaming.husbandry.core.service.mood.MoodRules;
import com.huskydreaming.husbandry.core.service.soil.SoilRules;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class BalanceConfigTest {

    private final List<String> unread = new ArrayList<>();

    @Test
    void theShippedFileMeansTheDefaults() throws Exception {
        try (var stream = getClass().getResourceAsStream("/" + BalanceConfig.FILE)) {
            assertThat(stream).isNotNull();
            var file = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));

            assertThat(BalanceConfig.read(file, unread::add)).isEqualTo(CoreSettings.DEFAULT);
            assertThat(unread).as("settings the shipped file has that Husbandry doesn't").isEmpty();
        }
    }

    @Test
    void anEmptyFileMeansTheDefaults() throws Exception {
        assertThat(read("")).isEqualTo(CoreSettings.DEFAULT);
    }

    @Test
    void everySettingChangesItsRule() throws Exception {
        var settings = read("""
                breeding:
                  mutation-chance: 0.1
                  close-kin-penalty: 0.6
                  distant-kin-penalty: 0.3
                  founder-carrier-chance: 0.2
                animals:
                  sizes: [0.8, 0.9, 1.0, 1.1, 1.2]
                  extra-produce: [-1, 0, 0, 1, 3]
                  egg-times: [2, 1.5, 1, 0.75, 0.5]
                  breeding-cooldowns: [3.0, 2.0, 1.0, 0.5, 0.25]
                  dry-milk-chances: [0.6, 0.3, 0.0, 0.0, 0.0]
                  extra-milk-chances: [0.0, 0.0, 0.1, 0.3, 0.6]
                rare-traits:
                  golden-fleece:
                    chance: 0.4
                    gold-nuggets: 5
                  double-yolk:
                    chance: 0.3
                    hatch-chance: 0.2
                    chicks: 3
                  lucky-foot:
                    chance: 0.7
                  truffle-snout:
                    dig-interval-seconds: 30
                    dig-chance: 0.25
                    treasure-chance: 0.05
                  sure-foot:
                    horn-regrowth-minutes: 20
                  rich-milk:
                    nutrition: 6
                    saturation: 7.2
                crops:
                  harvests: [0.5, 0.75, 1.0, 1.5, 2.0]
                  growth-speeds: [0.4, 0.7, 1.0, 1.3, 1.6]
                soil:
                  same-crop-wear: 15
                  other-crop-wear: 3
                  recovery-per-day: 8
                  bone-meal: 25
                  harvests: [0.4, 0.6, 0.8, 0.9, 1.0]
                mood:
                  check-interval-seconds: 30
                  change-per-check: 10
                  home-ground: 20
                  open-sky: 10
                  crowding-radius: 4
                  comfortable-neighbours: 6
                  crowding: 3
                  fed-by-hand: 25
                  hurt: 5
                  yields: [0.5, 0.8, 1.0, 1.2, 1.5]
                  breeding-chances: [0.1, 0.5, 1.0, 1.0, 1.0]
                """);

        assertThat(settings.genetics()).isEqualTo(new GeneticsRules(0.1, 0.6, 0.3, 0.2));
        assertThat(settings.effects()).isEqualTo(new EffectRules(
                List.of(0.8, 0.9, 1.0, 1.1, 1.2),
                List.of(-1, 0, 0, 1, 3),
                List.of(2.0, 1.5, 1.0, 0.75, 0.5),
                List.of(3.0, 2.0, 1.0, 0.5, 0.25),
                List.of(0.6, 0.3, 0.0, 0.0, 0.0),
                List.of(0.0, 0.0, 0.1, 0.3, 0.6)));
        assertThat(settings.rareTraits()).isEqualTo(new RareTraitRules(
                0.4, 5,
                0.3, 0.2, 3,
                0.7,
                Duration.ofSeconds(30), 0.25, 0.05,
                Duration.ofMinutes(20),
                6, 7.2f));
        assertThat(settings.crops()).isEqualTo(new CropRules(
                List.of(0.5, 0.75, 1.0, 1.5, 2.0), List.of(0.4, 0.7, 1.0, 1.3, 1.6)));
        assertThat(settings.soil()).isEqualTo(new SoilRules(15, 3, 8, 25, List.of(0.4, 0.6, 0.8, 0.9, 1.0)));
        assertThat(settings.mood()).isEqualTo(new MoodRules(Duration.ofSeconds(30), 10, 20, 10, 4, 6, 3, 25, 5,
                List.of(0.5, 0.8, 1.0, 1.2, 1.5), List.of(0.1, 0.5, 1.0, 1.0, 1.0)));
        assertThat(unread).isEmpty();
    }

    @Test
    void settingsLeftOutKeepTheValuesHusbandryComesWith() throws Exception {
        var settings = read("""
                soil:
                  bone-meal: 25
                """);

        assertThat(settings).isEqualTo(CoreSettings.DEFAULT.withSoil(SoilRules.DEFAULT.withBoneMeal(25)));
    }

    @Test
    void aValueThatCantWorkIsAMistakeNamingItsSetting() {
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                breeding:
                  mutation-chance: 1.5
                """)).withMessage("'breeding.mutation-chance' must be from 0 to 1, but was 1.5");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                soil:
                  recovery-per-day: 0
                """)).withMessage("'soil.recovery-per-day' must be from 1 to 24000, but was 0");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                rare-traits:
                  truffle-snout:
                    dig-interval-seconds: 0
                """)).withMessage("'rare-traits.truffle-snout.dig-interval-seconds' must be longer than 0");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                mood:
                  crowding-radius: 20
                """)).withMessage("'mood.crowding-radius' must be from 1 to 16, but was 20");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                mood:
                  breeding-chances: [0.0, 1.0, 1.0, 1.0, 2.0]
                """)).withMessage(
                        "'mood.breeding-chances' must all be chances from 0 to 1, but were [0.0, 1.0, 1.0, 1.0, 2.0]");
    }

    @Test
    void aListNeedsAValueForEachStarGrade() {
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                crops:
                  harvests: [0.6, 0.8, 1.0, 1.25]
                """)).withMessage("'crops.harvests' needs one value for each of the 5 grades, but has 4");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                animals:
                  sizes: 1.0
                """)).withMessage("'animals.sizes' must be a list, such as [1.0, 1.0, 1.0, 1.0, 1.0], but was 1.0");
    }

    @Test
    void textWhereANumberBelongsIsAMistake() {
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                soil:
                  bone-meal: lots
                """)).withMessage("'soil.bone-meal' must be a whole number, but was 'lots'");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                breeding:
                  mutation-chance: "0.05"
                """)).withMessage("'breeding.mutation-chance' must be a number, but was '0.05'");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                animals:
                  sizes: [0.85, 0.925, big, 1.05, 1.1]
                """)).withMessage("'animals.sizes' must be a list of numbers, but has 'big'");
    }

    @Test
    void aFractionWhereAWholeNumberBelongsIsAMistake() {
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                rare-traits:
                  golden-fleece:
                    gold-nuggets: 2.5
                """)).withMessage("'rare-traits.golden-fleece.gold-nuggets' must be a whole number, but was 2.5");
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                animals:
                  extra-produce: [-2, -1, 0, 1, 1.5]
                """)).withMessage("'animals.extra-produce' must be a list of whole numbers, but has 1.5");
    }

    @Test
    void aSettingWhereASectionBelongsIsAMistake() {
        assertThatIllegalArgumentException().isThrownBy(() -> read("""
                breeding: 5
                """)).withMessage("'breeding' must be a section of settings, but was 5");
    }

    @Test
    void settingsHusbandryDoesntHaveAreToldAndDoNothing() throws Exception {
        var settings = read("""
                breeding:
                  mutaton-chance: 0.5
                weather:
                  rain: 1
                """);

        assertThat(settings).isEqualTo(CoreSettings.DEFAULT);
        assertThat(unread).containsExactly("breeding.mutaton-chance", "weather.rain");
    }

    private CoreSettings read(String yaml) throws InvalidConfigurationException {
        var file = new YamlConfiguration();
        file.loadFromString(yaml);
        return BalanceConfig.read(file, unread::add);
    }
}
