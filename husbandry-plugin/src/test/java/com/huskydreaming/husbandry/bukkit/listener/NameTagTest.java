package com.huskydreaming.husbandry.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import io.papermc.paper.event.player.PlayerNameEntityEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Sheep;
import org.bukkit.event.entity.EntityBreedEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Paper says when a name tag names an animal, and the plugin records it. */
class NameTagTest {

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aNameTagIsRecordedInTheStudbook() {
        var ewe = trackedSheep();

        name(ewe, Component.text(" Daisy "), false);

        assertThat(SavedStudbook.stopAndRead(plugin, ewe.getUniqueId()).get(ewe.getUniqueId()).name())
                .isEqualTo("Daisy");
    }

    @Test
    void aNameTagAnotherPluginCancelledIsNotRecorded() {
        var ewe = trackedSheep();

        name(ewe, Component.text("Daisy"), true);

        assertThat(SavedStudbook.stopAndRead(plugin, ewe.getUniqueId()).get(ewe.getUniqueId()).name()).isNull();
    }

    @Test
    void namingAWildSheepAddsItToTheStudbook() {
        var stray = spawnSheep();

        name(stray, Component.text("Daisy"), false);

        assertThat(SavedStudbook.stopAndRead(plugin, stray.getUniqueId()).get(stray.getUniqueId()).name())
                .isEqualTo("Daisy");
    }

    @Test
    void namingAnAnimalHusbandryHasNeverSeenRecordsNothing() {
        var stray = spawnSheep();
        TestAnimals.forget(new BukkitHolders(new PdcTrees(plugin)), stray);

        name(stray, Component.text("Daisy"), false);

        assertThat(SavedStudbook.stopAndRead(plugin, stray.getUniqueId())).isEmpty();
    }

    /** A sheep in the studbook, because it has had young. */
    private Sheep trackedSheep() {
        var holders = new BukkitHolders(new PdcTrees(plugin));
        var ewe = spawnSheep();
        var ram = spawnSheep();
        TestAnimals.sex(holders, ewe, Sex.FEMALE);
        TestAnimals.sex(holders, ram, Sex.MALE);
        server.getPluginManager().callEvent(new EntityBreedEvent(spawnSheep(), ewe, ram, null, null, 0));
        return ewe;
    }

    private Sheep spawnSheep() {
        return world.spawn(new Location(world, 0, 64, 0), Sheep.class);
    }

    private void name(Sheep sheep, Component name, boolean cancelled) {
        var event = new PlayerNameEntityEvent(player, sheep, name, true);
        event.setCancelled(cancelled);
        server.getPluginManager().callEvent(event);
    }
}
