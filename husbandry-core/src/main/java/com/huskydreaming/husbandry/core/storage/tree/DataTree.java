package com.huskydreaming.husbandry.core.storage.tree;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * An immutable tree of named values, much like an NBT compound. Husbandry's storage formats write data trees, and each
 * platform stores them its own way: as persistent data containers on Paper, for example.
 *
 * <p>The {@code get} methods throw {@link CorruptDataException} when a value is missing or is the wrong kind, so a
 * format can simply ask for what it needs. The {@code find} methods return empty for a missing value instead.
 *
 * @param entries the values by key. Keys may only use a-z, 0-9, {@code .}, {@code _} and {@code -}, which every
 *                platform can store.
 */
public record DataTree(Map<String, DataValue> entries) {

    public static final DataTree EMPTY = new DataTree(Map.of());

    private static final Pattern VALID_KEY = Pattern.compile("[a-z0-9._-]+");

    public DataTree {
        entries = Map.copyOf(entries);
        entries.keySet().forEach(DataTree::requireValidKey);
    }

    public static DataTreeBuilder builder() {
        return new DataTreeBuilder();
    }

    public static String requireValidKey(String key) {
        Objects.requireNonNull(key, "key");
        if (!VALID_KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Data keys may only use a-z, 0-9, '.', '_' and '-', but got '" + key + "'");
        }
        return key;
    }

    public boolean has(String key) {
        return entries.containsKey(key);
    }

    public Set<String> keys() {
        return entries.keySet();
    }

    public int getInt(String key) {
        return get(key, IntValue.class).value();
    }

    public long getLong(String key) {
        return get(key, LongValue.class).value();
    }

    public String getString(String key) {
        return get(key, StringValue.class).value();
    }

    public List<Integer> getIntList(String key) {
        return get(key, IntListValue.class).values();
    }

    public List<String> getStringList(String key) {
        return get(key, StringListValue.class).values();
    }

    public DataTree getTree(String key) {
        return get(key, TreeValue.class).tree();
    }

    public Optional<String> findString(String key) {
        return find(key, StringValue.class).map(StringValue::value);
    }

    public Optional<List<String>> findStringList(String key) {
        return find(key, StringListValue.class).map(StringListValue::values);
    }

    public Optional<DataTree> findTree(String key) {
        return find(key, TreeValue.class).map(TreeValue::tree);
    }

    private <V extends DataValue> V get(String key, Class<V> kind) {
        return find(key, kind).orElseThrow(() -> new CorruptDataException("Missing '" + key + "'"));
    }

    private <V extends DataValue> Optional<V> find(String key, Class<V> kind) {
        var value = entries.get(key);
        if (value == null) {
            return Optional.empty();
        }
        if (!kind.isInstance(value)) {
            throw new CorruptDataException("'" + key + "' should be " + kind.getSimpleName() + ", but is " + value);
        }
        return Optional.of(kind.cast(value));
    }
}
