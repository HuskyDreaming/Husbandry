package com.huskydreaming.husbandry.core.storage.tree;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Builds a {@link DataTree}. Get one from {@link DataTree#builder()}. */
public final class DataTreeBuilder {

    private final Map<String, DataValue> entries = new LinkedHashMap<>();

    DataTreeBuilder() {
    }

    public DataTreeBuilder put(String key, DataValue value) {
        entries.put(DataTree.requireValidKey(key), Objects.requireNonNull(value, "value"));
        return this;
    }

    public DataTreeBuilder putInt(String key, int value) {
        return put(key, new IntValue(value));
    }

    public DataTreeBuilder putLong(String key, long value) {
        return put(key, new LongValue(value));
    }

    public DataTreeBuilder putString(String key, String value) {
        return put(key, new StringValue(value));
    }

    public DataTreeBuilder putIntList(String key, List<Integer> values) {
        return put(key, new IntListValue(values));
    }

    public DataTreeBuilder putStringList(String key, List<String> values) {
        return put(key, new StringListValue(values));
    }

    public DataTreeBuilder putTree(String key, DataTree tree) {
        return put(key, new TreeValue(tree));
    }

    public DataTree build() {
        return new DataTree(entries);
    }
}
