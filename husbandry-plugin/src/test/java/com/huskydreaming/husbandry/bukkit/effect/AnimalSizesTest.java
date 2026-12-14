package com.huskydreaming.husbandry.bukkit.effect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Sheep;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class AnimalSizesTest {

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private BukkitHolders holders;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aFiveStarAnimalLoadsTenPercentBigger() {
        var sheep = sheep(5);

        load(sheep);

        assertThat(TestAnimals.sizeModifier(plugin, sheep)).satisfies(modifier -> {
            assertThat(modifier.getAmount()).isCloseTo(0.1, within(1e-9));
            assertThat(modifier.getOperation()).isEqualTo(AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        });
    }

    @Test
    void aOneStarAnimalLoadsSmaller() {
        var sheep = sheep(1);

        load(sheep);

        assertThat(TestAnimals.sizeModifier(plugin, sheep).getAmount()).isCloseTo(-0.15, within(1e-9));
    }

    @Test
    void aThreeStarAnimalStaysNormalSize() {
        var average = sheep(3);

        load(average);

        assertThat(TestAnimals.sizeModifier(plugin, average)).isNull();
    }

    @Test
    void loadingAgainNeverStacksSizes() {
        var sheep = sheep(5);

        load(sheep);
        load(sheep);

        assertThat(sheep.getAttribute(Attribute.SCALE).getModifiers()).hasSize(1);
    }

    private Sheep sheep(int grade) {
        var sheep = world.spawn(new Location(world, 0, 64, 0), Sheep.class);
        TestAnimals.canScale(sheep);
        TestAnimals.track(holders, sheep, grade);
        return sheep;
    }

    private void load(Entity... entities) {
        server.getPluginManager().callEvent(
                new EntitiesLoadEvent(entities[0].getLocation().getChunk(), List.of(entities)));
    }
}
