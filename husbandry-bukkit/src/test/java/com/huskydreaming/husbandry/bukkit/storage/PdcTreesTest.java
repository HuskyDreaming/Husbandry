package com.huskydreaming.husbandry.bukkit.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huskydreaming.husbandry.core.storage.CorruptDataException;
import com.huskydreaming.husbandry.core.storage.tree.DataTree;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Sheep;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class PdcTreesTest {

    private PdcTrees trees;
    private PersistentDataContainer container;

    @BeforeEach
    void setUp() {
        var server = MockBukkit.mock();
        var world = server.addSimpleWorld("world");
        trees = new PdcTrees(MockBukkit.createMockPlugin());
        container = world.spawn(new Location(world, 0, 64, 0), Sheep.class).getPersistentDataContainer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void storesEveryKindOfValue() {
        var tree = DataTree.builder()
                .putInt("int", 7)
                .putLong("long", 1_765_612_800_000L)
                .putString("text", "sheep")
                .putIntList("ints", List.of(5, 3))
                .putStringList("texts", List.of("a", "b"))
                .putTree("child", DataTree.builder().putInt("depth", 2).build())
                .build();

        trees.write(container, "sample", tree);

        assertThat(trees.read(container, "sample")).contains(tree);
    }

    @Test
    void nothingStoredReadsAsEmpty() {
        assertThat(trees.read(container, "sample")).isEmpty();
    }

    @Test
    void somethingElseUnderTheNameIsDamagedData() {
        container.set(trees.key("sample"), PersistentDataType.STRING, "not a tree");

        assertThatThrownBy(() -> trees.read(container, "sample")).isInstanceOf(CorruptDataException.class);
    }

    @Test
    void removeDeletesTheTree() {
        trees.write(container, "sample", DataTree.builder().putInt("int", 1).build());

        trees.remove(container, "sample");

        assertThat(trees.read(container, "sample")).isEmpty();
    }
}
