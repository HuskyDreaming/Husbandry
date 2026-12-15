package com.huskydreaming.husbandry.bukkit.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.bukkit.text.Languages;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MissingSettingsTest {

    /** The files Husbandry writes for server owners to edit, as it comes with them. */
    private static final List<String> SHIPPED = List.of("config.yml", BalanceConfig.FILE, Languages.ENGLISH_RESOURCE);
    /** The same files as Husbandry 0.13.0, the last version before mood, came with them. */
    private static final String UPGRADE_FROM = "upgrade/0.13.0/";

    private static final String SHIPPED_TEXT = """
            # Husbandry's settings.

            breeding:
              # How often a gene shifts.
              mutation-chance: 0.05
              # How often close kin lose a grade.
              close-kin-penalty: 0.5

            # How moods change.
            mood:
              # How often an animal looks around.
              check-interval-seconds: 60
              yields: [0.75, 0.9, 1.0, 1.1, 1.25]
            """;

    @Test
    void addsAMissingSectionAtTheEndWithItsComments() {
        var current = """
                # Husbandry's settings.

                breeding:
                  # How often a gene shifts.
                  mutation-chance: 0.05
                  # How often close kin lose a grade.
                  close-kin-penalty: 0.5
                """;

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.text()).isEqualTo(SHIPPED_TEXT);
        assertThat(outcome.added()).containsExactly("mood");
        assertThat(outcome.left()).isEmpty();
    }

    @Test
    void keepsTheOwnersValuesCommentsOrderAndIndent() {
        var current = """
                mood:
                    yields: [1, 1, 1, 1, 1]   # Mood doesn't matter here.
                # Our own breeding.
                breeding:

                    close-kin-penalty: 0.9
                """;

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.text()).isEqualTo("""
                mood:
                    yields: [1, 1, 1, 1, 1]   # Mood doesn't matter here.
                    # How often an animal looks around.
                    check-interval-seconds: 60
                # Our own breeding.
                breeding:

                    close-kin-penalty: 0.9
                    # How often a gene shifts.
                    mutation-chance: 0.05
                """);
        assertThat(outcome.added()).containsExactly("breeding.mutation-chance", "mood.check-interval-seconds");
        var merged = yaml(outcome.text());
        assertThat(merged.getDoubleList("mood.yields")).containsOnly(1.0);
        assertThat(merged.getDouble("breeding.close-kin-penalty")).isEqualTo(0.9);
    }

    @Test
    void leavesAFileThatHasEverythingAsItIs() {
        var current = SHIPPED_TEXT.replace("0.05", "0.2") + "# Our notes.\n";

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.changed()).isFalse();
        assertThat(outcome.text()).isSameAs(current);
    }

    @Test
    void keepsWindowsLineEndsAndAByteOrderMark() {
        var current = "﻿breeding:\r\n  mutation-chance: 0.1\r\n";

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.text()).startsWith("﻿breeding:\r\n  mutation-chance: 0.1\r\n").doesNotContain("\r\r")
                .doesNotContainPattern("[^\\r]\\n");
        assertThat(outcome.added()).containsExactly("breeding.close-kin-penalty", "mood");
    }

    @Test
    void leavesAFileThatIsntYamlForItsReaderToReport() {
        var current = "breeding: [0.05\n";

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.text()).isSameAs(current);
        assertThat(outcome.changed()).isFalse();
        assertThat(outcome.left()).isEmpty();
    }

    @Test
    void addsNothingUnderASettingWhereASectionBelongs() {
        var current = "breeding: 0.05\nmood:\n  check-interval-seconds: 30\n  yields: [1, 1, 1, 1, 1]\n";

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.changed()).isFalse();
        assertThat(outcome.left()).isEmpty();
    }

    @Test
    void leavesWhatGoesInASectionWrittenOnOneLine() {
        var current = "breeding: {mutation-chance: 0.1}\nmood:\n  check-interval-seconds: 30\n  yields: [1, 1, 1, 1, 1]\n";

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.changed()).isFalse();
        assertThat(outcome.text()).isSameAs(current);
        assertThat(outcome.left()).containsExactly("breeding.close-kin-penalty");
    }

    @Test
    void opensASectionTheOwnerEmptied() {
        var current = "breeding: {}\nmood:\n  check-interval-seconds: 30\n  yields: [1, 1, 1, 1, 1]\n";

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.text()).startsWith("""
                breeding:
                  # How often a gene shifts.
                  mutation-chance: 0.05
                  # How often close kin lose a grade.
                  close-kin-penalty: 0.5
                mood:
                """);
        assertThat(outcome.left()).isEmpty();
    }

    @Test
    void leavesASettingWhoseLineIsThereWithNoValue() {
        var current = "breeding:\n  mutation-chance:\n  close-kin-penalty: 0.5\nmood:\n"
                + "  check-interval-seconds: 30\n  yields: [1, 1, 1, 1, 1]\n";

        var outcome = MissingSettings.add(current, SHIPPED_TEXT);

        assertThat(outcome.text()).isSameAs(current);
        assertThat(outcome.left()).containsExactly("breeding.mutation-chance");
    }

    @Test
    void fillsAnEmptyFile() {
        var outcome = MissingSettings.add("", SHIPPED_TEXT);

        assertThat(values(yaml(outcome.text()))).isEqualTo(values(yaml(SHIPPED_TEXT)));
        assertThat(outcome.added()).containsExactly("breeding", "mood");
    }

    @Test
    void writesTheFileOnlyWhenItAddsSomething(@TempDir Path folder) throws IOException {
        var file = folder.resolve(BalanceConfig.FILE);
        Files.writeString(file, SHIPPED_TEXT);
        var unchanged = Files.getLastModifiedTime(file);

        assertThat(MissingSettings.addTo(file, SHIPPED_TEXT).changed()).isFalse();
        assertThat(Files.getLastModifiedTime(file)).isEqualTo(unchanged);

        Files.writeString(file, "breeding:\n  mutation-chance: 0.2\n");
        MissingSettings.addTo(file, SHIPPED_TEXT);

        var merged = yaml(Files.readString(file));
        assertThat(merged.getDouble("breeding.mutation-chance")).isEqualTo(0.2);
        assertThat(merged.getInt("mood.check-interval-seconds")).isEqualTo(60);
        try (var files = Files.list(folder)) {
            assertThat(files).containsExactly(file);
        }
    }

    @Test
    void bringsBalanceFrom0_13_0UpToDate() {
        var old = resource(UPGRADE_FROM + BalanceConfig.FILE);
        var shipped = resource(BalanceConfig.FILE);

        var outcome = MissingSettings.add(old, shipped);

        assertThat(outcome.added()).containsExactly("mood");
        assertThat(outcome.left()).isEmpty();
        assertThat(outcome.text()).startsWith(old.stripTrailing());
        assertThat(values(yaml(outcome.text()))).isEqualTo(values(yaml(shipped)));
    }

    @Test
    void bringsEnglishFrom0_13_0UpToDate() {
        var old = resource(UPGRADE_FROM + Languages.ENGLISH_RESOURCE);
        var shipped = resource(Languages.ENGLISH_RESOURCE);

        var outcome = MissingSettings.add(old, shipped);

        assertThat(outcome.added()).containsExactly("ledger.page.mood", "ledger.page.moods", "breeding.too-unhappy");
        assertThat(outcome.left()).isEmpty();
        assertThat(values(yaml(outcome.text()))).isEqualTo(values(yaml(shipped)));
    }

    /** Every setting and section of every file Husbandry comes with goes back in when it's taken out. */
    @ParameterizedTest(name = "{0} without {1}")
    @MethodSource("everySetting")
    void putsBackAnySettingTakenOut(String file, String path) {
        var shipped = resource(file);
        var current = without(shipped, path);
        assertThat(yaml(current).contains(path)).as("taken out").isFalse();

        var outcome = MissingSettings.add(current, shipped);

        assertThat(outcome.added()).containsExactly(path);
        assertThat(values(yaml(outcome.text()))).isEqualTo(values(yaml(shipped)));
    }

    static Stream<Arguments> everySetting() {
        return SHIPPED.stream().flatMap(file -> {
            var shipped = yaml(resource(file));
            return shipped.getKeys(true).stream()
                    .filter(path -> onlyChildOf(shipped, path) == null)
                    .map(path -> Arguments.of(file, path));
        });
    }

    /** The section this setting is the only thing in, which taking it out would leave with no value at all. */
    private static String onlyChildOf(YamlConfiguration yaml, String path) {
        int dot = path.lastIndexOf('.');
        if (dot < 0) {
            return null;
        }
        var parent = path.substring(0, dot);
        return Objects.requireNonNull(yaml.getConfigurationSection(parent)).getKeys(false).size() == 1 ? parent : null;
    }

    /** The text without the lines of a setting or section, and the comments right above it. */
    private static String without(String text, String path) {
        var lines = new ArrayList<>(text.lines().toList());
        int at = -1;
        int indent = -1;
        for (var key : path.split("\\.")) {
            int childIndent = -1;
            int found = -1;
            for (int index = at + 1; index < lines.size(); index++) {
                var line = lines.get(index);
                if (line.isBlank() || line.strip().startsWith("#")) {
                    continue;
                }
                int lineIndent = indentOf(line);
                if (lineIndent <= indent) {
                    break;
                }
                if (childIndent < 0) {
                    childIndent = lineIndent;
                }
                if (lineIndent == childIndent && line.strip().startsWith(key + ":")) {
                    found = index;
                    break;
                }
            }
            assertThat(found).as("line of %s", path).isNotNegative();
            at = found;
            indent = childIndent;
        }
        int end = at;
        for (int index = at + 1; index < lines.size(); index++) {
            var line = lines.get(index);
            if (line.isBlank() || line.strip().startsWith("#")) {
                continue;
            }
            if (indentOf(line) <= indent) {
                break;
            }
            end = index;
        }
        int start = at;
        while (start > 0 && lines.get(start - 1).strip().startsWith("#") && indentOf(lines.get(start - 1)) == indent) {
            start--;
        }
        lines.subList(start, end + 1).clear();
        return String.join("\n", lines) + "\n";
    }

    private static int indentOf(String line) {
        return line.length() - line.stripLeading().length();
    }

    /** Every setting's value by its path, with sections as their paths alone. */
    private static Map<String, Object> values(YamlConfiguration yaml) {
        var values = new LinkedHashMap<String, Object>();
        for (var path : yaml.getKeys(true)) {
            values.put(path, yaml.isConfigurationSection(path) ? "section" : yaml.get(path));
        }
        return values;
    }

    private static YamlConfiguration yaml(String text) {
        var yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
        } catch (InvalidConfigurationException exception) {
            throw new AssertionError("Not YAML: " + text, exception);
        }
        return yaml;
    }

    private static String resource(String name) {
        try (var stream = MissingSettingsTest.class.getResourceAsStream("/" + name)) {
            assertThat(stream).as(name).isNotNull();
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new AssertionError(exception);
        }
    }
}
