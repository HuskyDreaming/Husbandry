package com.huskydreaming.husbandry.bukkit.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.Nullable;

/**
 * Adds to a server's copy of one of Husbandry's files what the copy Husbandry comes with has and it hasn't, such as the
 * settings a new version brings, so that server owners find them. Each goes in with Husbandry's value and the comments
 * above it, at the end of the section it belongs in, or of the file. Nothing else in the file changes: not the owner's
 * values, nor their comments, order or spacing.
 *
 * <p>The file is changed as text, one setting at a time, and each change is kept only if the file still reads as YAML,
 * with every value it had and the new setting as Husbandry has it. A setting that can't go in that way, such as one in
 * a section written on a single line, is left out, for the server owner to be told.
 */
@UtilityClass
public class MissingSettings {

    /** Joins the names in a setting's path, as in {@code mood.hurt}. */
    private static final String SEPARATOR = ".";
    private static final String COMMENT = "#";
    private static final String BYTE_ORDER_MARK = "﻿";
    private static final String WINDOWS_LINE_END = "\r\n";
    private static final String LINE_END = "\n";
    private static final String BLANK_LINE = "";
    private static final String SPACE = " ";
    private static final Pattern LINE_BREAK = Pattern.compile("\\R");
    /** Splitting keeps a last, empty piece for text that ends with a line break. */
    private static final int KEEP_EMPTY_PIECES = -1;
    /** The temporary copy a changed file is written to before it takes the file's place. */
    private static final String TEMPORARY_SUFFIX = ".tmp";

    /** A line that starts a setting or section: its indent, then its key, bare or in quotes, then a colon. */
    private static final Pattern KEY = Pattern.compile(
            "^( *)(?:\"([^\"]*)\"|'([^']*)'|([^\\s#'\"\\[{\\-][^:#]*?))\\s*:(?:\\s|$)");
    private static final int DOUBLE_QUOTED = 2;
    private static final int SINGLE_QUOTED = 3;
    private static final int BARE = 4;
    /** A section with nothing in it, written on its own line as {@code name: {}}. */
    private static final Pattern EMPTY_SECTION = Pattern.compile(":\\s*\\{\\s*}\\s*$");
    private static final String OPENED_SECTION = ":";

    /**
     * What adding did.
     *
     * @param text  the file's text, with what was added
     * @param added the path of each setting or section added, such as {@code mood}, in the order they went in
     * @param left  the path of each one that couldn't be added without changing the rest of the file
     */
    public record Outcome(String text, List<String> added, List<String> left) {

        public Outcome {
            added = List.copyOf(added);
            left = List.copyOf(left);
        }

        /** Whether anything was added, so the file needs writing. */
        public boolean changed() {
            return !added.isEmpty();
        }
    }

    /**
     * Adds what the file is missing, and writes it back if anything was added.
     *
     * @param shipped the text of the copy Husbandry comes with
     */
    public static Outcome addTo(Path file, String shipped) throws IOException {
        var outcome = add(Files.readString(file, StandardCharsets.UTF_8), shipped);
        if (outcome.changed()) {
            write(file, outcome.text());
        }
        return outcome;
    }

    /**
     * The text of a file with what the shipped text has and it hasn't added. A file that isn't YAML is left as it is,
     * for whatever reads it to report.
     */
    public static Outcome add(String current, String shipped) {
        var original = load(current);
        var defaults = load(shipped);
        if (original == null || defaults == null) {
            return new Outcome(current, List.of(), List.of());
        }
        var missing = missing(original, defaults);
        if (missing.isEmpty()) {
            return new Outcome(current, List.of(), List.of());
        }

        boolean marked = current.startsWith(BYTE_ORDER_MARK);
        var body = marked ? current.substring(BYTE_ORDER_MARK.length()) : current;
        var lineEnd = body.contains(WINDOWS_LINE_END) ? WINDOWS_LINE_END : LINE_END;
        var lines = lines(body);
        var shippedLines = lines(shipped.startsWith(BYTE_ORDER_MARK)
                ? shipped.substring(BYTE_ORDER_MARK.length())
                : shipped);

        var accepted = original;
        var added = new ArrayList<String>();
        var left = new ArrayList<String>();
        for (var path : missing) {
            var changed = insert(lines, shippedLines, path);
            var candidate = changed == null ? null : load(String.join(LINE_END, changed));
            if (candidate != null && sameValues(accepted, candidate) && sameAt(defaults, candidate, path)) {
                lines = changed;
                accepted = candidate;
                added.add(path);
            } else {
                left.add(path);
            }
        }
        if (added.isEmpty()) {
            return new Outcome(current, added, left);
        }
        var text = (marked ? BYTE_ORDER_MARK : BLANK_LINE) + String.join(lineEnd, lines) + lineEnd;
        return new Outcome(text, added, left);
    }

    /**
     * The path of each setting or section the shipped file has and the current one hasn't, in the shipped file's order.
     * A section missing as a whole is named alone, not with everything in it. Nothing is missing under something the
     * owner has made a setting where a section belongs, a mistake reported where the file is read.
     */
    private static List<String> missing(YamlConfiguration current, YamlConfiguration defaults) {
        var missing = new ArrayList<String>();
        for (var path : defaults.getKeys(true)) {
            if (!current.contains(path) && !under(missing, path) && underSections(current, path)) {
                missing.add(path);
            }
        }
        return missing;
    }

    private static boolean under(List<String> sections, String path) {
        return sections.stream().anyMatch(section -> path.startsWith(section + SEPARATOR));
    }

    private static boolean underSections(YamlConfiguration current, String path) {
        for (int dot = path.indexOf(SEPARATOR); dot >= 0; dot = path.indexOf(SEPARATOR, dot + 1)) {
            var above = path.substring(0, dot);
            if (current.contains(above) && !current.isConfigurationSection(above)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The lines with the shipped lines for the setting or section, and the comments right above it, put in at the end
     * of the section it belongs in, at that section's indent, or at the end of the file after a blank line.
     *
     * @return null if there is nowhere in the text to put it, or the text has a line for it already, with no value
     */
    private static @Nullable List<String> insert(List<String> lines, List<String> shipped, String path) {
        var keys = keyLines(lines);
        var shippedKeys = keyLines(shipped);
        var at = shippedKeys.get(path);
        if (at == null || keys.containsKey(path)) {
            return null;
        }
        int indent = indentOf(shipped.get(at));
        int start = at;
        while (start > 0 && isComment(shipped.get(start - 1)) && indentOf(shipped.get(start - 1)) == indent) {
            start--;
        }
        var block = shipped.subList(start, end(shipped, at, indent) + 1);

        var changed = new ArrayList<>(lines);
        int dot = path.lastIndexOf(SEPARATOR);
        if (dot < 0) {
            if (!changed.isEmpty() && !changed.getLast().isBlank()) {
                changed.add(BLANK_LINE);
            }
            changed.addAll(shift(block, -indent));
            return changed;
        }

        var parent = path.substring(0, dot);
        var parentAt = keys.get(parent);
        var shippedParentAt = shippedKeys.get(parent);
        if (parentAt == null || shippedParentAt == null) {
            return null;
        }
        int parentIndent = indentOf(lines.get(parentAt));
        int parentEnd = end(lines, parentAt, parentIndent);
        int childIndent = parentEnd > parentAt
                ? firstContentIndent(lines, parentAt + 1)
                : parentIndent + indent - indentOf(shipped.get(shippedParentAt));
        if (parentEnd == parentAt) {
            // A section the owner emptied is written as name: {}, which can only take what goes in it once opened.
            changed.set(parentAt, EMPTY_SECTION.matcher(lines.get(parentAt)).replaceFirst(OPENED_SECTION));
        }
        changed.addAll(parentEnd + 1, shift(block, childIndent - indent));
        return changed;
    }

    /**
     * The index of the line each setting or section starts on, by its path. Lines that start none, such as comments and
     * the items of a list, are left out.
     */
    private static Map<String, Integer> keyLines(List<String> lines) {
        var paths = new HashMap<String, Integer>();
        var open = new ArrayDeque<Level>();
        for (int index = 0; index < lines.size(); index++) {
            var line = lines.get(index);
            if (!isContent(line)) {
                continue;
            }
            int indent = indentOf(line);
            while (!open.isEmpty() && open.peek().indent() >= indent) {
                open.pop();
            }
            var key = keyOf(line);
            if (key == null) {
                continue;
            }
            var path = open.isEmpty() ? key : open.peek().path() + SEPARATOR + key;
            paths.putIfAbsent(path, index);
            open.push(new Level(indent, path));
        }
        return paths;
    }

    /** A section open at some point in a file, with the indent of the line that starts it. */
    private record Level(int indent, String path) {
    }

    /** The key a line starts, or null if it starts none. */
    private static @Nullable String keyOf(String line) {
        var matcher = KEY.matcher(line);
        if (!matcher.find()) {
            return null;
        }
        for (int group : new int[] {DOUBLE_QUOTED, SINGLE_QUOTED, BARE}) {
            if (matcher.group(group) != null) {
                return matcher.group(group);
            }
        }
        return null;
    }

    /** The last line of what starts at this line: the last line indented further, before one that isn't. */
    private static int end(List<String> lines, int at, int indent) {
        int end = at;
        for (int index = at + 1; index < lines.size(); index++) {
            var line = lines.get(index);
            if (!isContent(line)) {
                continue;
            }
            if (indentOf(line) <= indent) {
                break;
            }
            end = index;
        }
        return end;
    }

    private static int firstContentIndent(List<String> lines, int from) {
        for (int index = from; index < lines.size(); index++) {
            if (isContent(lines.get(index))) {
                return indentOf(lines.get(index));
            }
        }
        throw new IllegalArgumentException("No setting after line " + from);
    }

    /** The lines moved right by this many spaces, or left for a number below 0. Blank lines stay blank. */
    private static List<String> shift(List<String> lines, int by) {
        return lines.stream()
                .map(line -> line.isBlank() ? BLANK_LINE
                        : by >= 0 ? SPACE.repeat(by) + line : line.substring(Math.min(-by, indentOf(line))))
                .toList();
    }

    /** Whether every value the expected settings have, the actual ones have too. */
    private static boolean sameValues(ConfigurationSection expected, ConfigurationSection actual) {
        for (var path : expected.getKeys(true)) {
            boolean same = expected.isConfigurationSection(path)
                    ? actual.isConfigurationSection(path)
                    : Objects.equals(expected.get(path), actual.get(path));
            if (!same) {
                return false;
            }
        }
        return true;
    }

    /** Whether the actual settings have the setting or section at this path just as the shipped ones have it. */
    private static boolean sameAt(ConfigurationSection shipped, ConfigurationSection actual, String path) {
        if (!actual.contains(path)) {
            return false;
        }
        if (!shipped.isConfigurationSection(path)) {
            return Objects.equals(shipped.get(path), actual.get(path));
        }
        var section = actual.getConfigurationSection(path);
        return section != null && sameValues(Objects.requireNonNull(shipped.getConfigurationSection(path)), section);
    }

    private static List<String> lines(String text) {
        var lines = new ArrayList<>(List.of(LINE_BREAK.split(text, KEEP_EMPTY_PIECES)));
        if (!lines.isEmpty() && lines.getLast().isEmpty()) {
            lines.removeLast();
        }
        return lines;
    }

    private static int indentOf(String line) {
        int indent = 0;
        while (indent < line.length() && line.charAt(indent) == SPACE.charAt(0)) {
            indent++;
        }
        return indent;
    }

    private static boolean isComment(String line) {
        return line.strip().startsWith(COMMENT);
    }

    private static boolean isContent(String line) {
        return !line.isBlank() && !isComment(line);
    }

    private static @Nullable YamlConfiguration load(String text) {
        var yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
            return yaml;
        } catch (InvalidConfigurationException exception) {
            return null;
        }
    }

    /** Writes the file whole or not at all, so a crash while writing can't leave half a file. */
    private static void write(Path file, String text) throws IOException {
        var temporary = file.resolveSibling(file.getFileName() + TEMPORARY_SUFFIX);
        Files.writeString(temporary, text, StandardCharsets.UTF_8);
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
