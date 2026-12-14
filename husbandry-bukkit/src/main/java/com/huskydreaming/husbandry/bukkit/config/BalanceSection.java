package com.huskydreaming.husbandry.bukkit.config;

import com.huskydreaming.husbandry.core.rule.InvalidRuleException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import org.bukkit.configuration.ConfigurationSection;

/**
 * A section of {@value BalanceConfig#FILE}, read a setting at a time into rules. A setting the file leaves out keeps
 * the rules' value, and a mistake names the setting it is in, such as {@code 'breeding.mutation-chance'}.
 */
public final class BalanceSection {

    /** Joins a section's name to the names in it, as in {@code breeding.mutation-chance}. */
    private static final String SEPARATOR = ".";
    /** Where the whole file is. */
    private static final String TOP = "";

    private final ConfigurationSection file;
    private final String path;
    /** Every section and setting read so far, in any section of the file. */
    private final Set<String> read;

    /** The whole file, with nothing read yet. */
    public BalanceSection(ConfigurationSection file) {
        this(file, TOP, new HashSet<>());
    }

    private BalanceSection(ConfigurationSection file, String path, Set<String> read) {
        this.file = file;
        this.path = path;
        this.read = read;
    }

    /**
     * A section in this one, with no settings if the file leaves it out.
     *
     * @throws IllegalArgumentException if the file has a setting in its place
     */
    public BalanceSection section(String name) {
        var at = at(name);
        read.add(at);
        if (file.contains(at) && !file.isConfigurationSection(at)) {
            throw mistake(at, "must be a section of settings, but was " + shown(file.get(at)));
        }
        return new BalanceSection(file, at, read);
    }

    /**
     * The rules with a number setting in place of their own, if the file has it.
     *
     * @throws IllegalArgumentException if it isn't a number, or the rules can't work with it
     */
    public <R> R number(R rules, String name, BiFunction<R, Double, R> change) {
        return apply(rules, name, BalanceSection::number, change);
    }

    /** As {@link #number}, for a setting that must be a whole number. */
    public <R> R wholeNumber(R rules, String name, BiFunction<R, Integer, R> change) {
        return apply(rules, name, BalanceSection::wholeNumber, change);
    }

    /** As {@link #number}, for a list of numbers, such as one for each star grade. */
    public <R> R numbers(R rules, String name, BiFunction<R, List<Double>, R> change) {
        return apply(rules, name, BalanceSection::numbers, change);
    }

    /** As {@link #number}, for a list of whole numbers. */
    public <R> R wholeNumbers(R rules, String name, BiFunction<R, List<Integer>, R> change) {
        return apply(rules, name, BalanceSection::wholeNumbers, change);
    }

    /** The whole path of each setting in the file that nothing read, such as a misspelt one, in order. */
    public List<String> unread() {
        return file.getKeys(true).stream()
                .filter(key -> !read.contains(key) && !file.isConfigurationSection(key))
                .sorted()
                .toList();
    }

    private <R, V> R apply(R rules, String name, BiFunction<String, Object, V> reader, BiFunction<R, V, R> change) {
        var at = at(name);
        read.add(at);
        var value = file.get(at);
        if (value == null) {
            return rules;
        }
        var setting = reader.apply(at, value);
        try {
            return change.apply(rules, setting);
        } catch (InvalidRuleException exception) {
            throw mistake(at, exception.problem());
        }
    }

    private String at(String name) {
        return path.equals(TOP) ? name : path + SEPARATOR + name;
    }

    private static double number(String at, Object value) {
        if (value instanceof Number number && Double.isFinite(number.doubleValue())) {
            return number.doubleValue();
        }
        throw mistake(at, "must be a number, but was " + shown(value));
    }

    private static int wholeNumber(String at, Object value) {
        if (value instanceof Integer whole) {
            return whole;
        }
        throw mistake(at, "must be a whole number, but was " + shown(value));
    }

    private static List<Double> numbers(String at, Object value) {
        var numbers = new ArrayList<Double>();
        for (var item : list(at, value)) {
            if (!(item instanceof Number number && Double.isFinite(number.doubleValue()))) {
                throw mistake(at, "must be a list of numbers, but has " + shown(item));
            }
            numbers.add(number.doubleValue());
        }
        return numbers;
    }

    private static List<Integer> wholeNumbers(String at, Object value) {
        var numbers = new ArrayList<Integer>();
        for (var item : list(at, value)) {
            if (!(item instanceof Integer whole)) {
                throw mistake(at, "must be a list of whole numbers, but has " + shown(item));
            }
            numbers.add(whole);
        }
        return numbers;
    }

    private static List<?> list(String at, Object value) {
        if (value instanceof List<?> list) {
            return list;
        }
        throw mistake(at, "must be a list, such as [1.0, 1.0, 1.0, 1.0, 1.0], but was " + shown(value));
    }

    /** A value as the file has it, with text in quotes so that a number written as text shows as text. */
    private static String shown(Object value) {
        return switch (value) {
            case String text -> "'" + text + "'";
            case ConfigurationSection _ -> "a section";
            default -> String.valueOf(value);
        };
    }

    private static IllegalArgumentException mistake(String at, String problem) {
        return new IllegalArgumentException("'" + at + "' " + problem);
    }
}
