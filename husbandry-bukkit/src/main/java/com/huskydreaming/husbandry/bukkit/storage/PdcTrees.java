package com.huskydreaming.husbandry.bukkit.storage;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import com.huskydreaming.husbandry.core.storage.tree.DataValue;
import com.huskydreaming.husbandry.core.storage.tree.IntListValue;
import com.huskydreaming.husbandry.core.storage.tree.IntValue;
import com.huskydreaming.husbandry.core.storage.tree.LongValue;
import com.huskydreaming.husbandry.core.storage.tree.StringListValue;
import com.huskydreaming.husbandry.core.storage.tree.StringValue;
import com.huskydreaming.husbandry.core.storage.tree.TreeValue;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataAdapterContext;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Stores {@link DataTree}s in the server's persistent data containers, which the server saves along with the entity,
 * chunk or item they belong to. Each tree becomes a nested container, with every key in the plugin's namespace.
 */
public final class PdcTrees {

    private final Plugin plugin;
    /** The namespace of the plugin's keys, as {@link NamespacedKey#NamespacedKey(Plugin, String)} names it. */
    private final String namespace;

    public PdcTrees(Plugin plugin) {
        this.plugin = plugin;
        this.namespace = plugin.getName().toLowerCase(Locale.ROOT);
    }

    public NamespacedKey key(String name) {
        return new NamespacedKey(plugin, name);
    }

    /** @throws CorruptDataException if something is stored under the name but it isn't a tree Husbandry wrote */
    public Optional<DataTree> read(PersistentDataContainer container, String name) {
        var key = key(name);
        if (!container.has(key)) {
            return Optional.empty();
        }
        if (!container.has(key, PersistentDataType.TAG_CONTAINER)) {
            throw new CorruptDataException("'" + key + "' isn't a Husbandry data tree");
        }
        return Optional.of(toTree(require(container, key, PersistentDataType.TAG_CONTAINER)));
    }

    public void write(PersistentDataContainer container, String name, DataTree tree) {
        container.set(key(name), PersistentDataType.TAG_CONTAINER, toContainer(tree, container.getAdapterContext()));
    }

    public void remove(PersistentDataContainer container, String name) {
        container.remove(key(name));
    }

    private PersistentDataContainer toContainer(DataTree tree, PersistentDataAdapterContext context) {
        var container = context.newPersistentDataContainer();
        tree.entries().forEach((name, value) -> {
            var key = key(name);
            switch (value) {
                case IntValue(int number) -> container.set(key, PersistentDataType.INTEGER, number);
                case LongValue(long number) -> container.set(key, PersistentDataType.LONG, number);
                case StringValue(String text) -> container.set(key, PersistentDataType.STRING, text);
                case IntListValue(var numbers) -> container.set(key, PersistentDataType.INTEGER_ARRAY,
                        numbers.stream().mapToInt(Integer::intValue).toArray());
                case StringListValue(var texts) -> container.set(key, PersistentDataType.LIST.strings(), texts);
                case TreeValue(DataTree child) ->
                        container.set(key, PersistentDataType.TAG_CONTAINER, toContainer(child, context));
            }
        });
        return container;
    }

    private DataTree toTree(PersistentDataContainer container) {
        var tree = DataTree.builder();
        for (var key : container.getKeys()) {
            if (key.getNamespace().equals(namespace)) {
                tree.put(key.getKey(), toValue(container, key));
            }
        }
        return tree.build();
    }

    private DataValue toValue(PersistentDataContainer container, NamespacedKey key) {
        if (container.has(key, PersistentDataType.INTEGER)) {
            return new IntValue(require(container, key, PersistentDataType.INTEGER));
        }
        if (container.has(key, PersistentDataType.LONG)) {
            return new LongValue(require(container, key, PersistentDataType.LONG));
        }
        if (container.has(key, PersistentDataType.STRING)) {
            return new StringValue(require(container, key, PersistentDataType.STRING));
        }
        if (container.has(key, PersistentDataType.INTEGER_ARRAY)) {
            var numbers = require(container, key, PersistentDataType.INTEGER_ARRAY);
            return new IntListValue(Arrays.stream(numbers).boxed().toList());
        }
        if (container.has(key, PersistentDataType.TAG_CONTAINER)) {
            return new TreeValue(toTree(require(container, key, PersistentDataType.TAG_CONTAINER)));
        }
        if (container.has(key, PersistentDataType.LIST.strings())) {
            return new StringListValue(require(container, key, PersistentDataType.LIST.strings()));
        }
        throw new CorruptDataException("'" + key + "' holds a kind of value Husbandry never stores");
    }

    private static <P, C> C require(PersistentDataContainer container, NamespacedKey key,
                                    PersistentDataType<P, C> type) {
        var value = container.get(key, type);
        if (value == null) {
            throw new CorruptDataException("Missing '" + key + "'");
        }
        return value;
    }
}
