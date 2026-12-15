package com.huskydreaming.husbandry.bukkit.effect;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.service.mood.Surroundings;
import com.huskydreaming.husbandry.paper.PaperSupport;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

/**
 * Animals looking around themselves, without the rest of Husbandry running: its own listeners would set going checks
 * of their own for every animal spawned here. With the default rules, a mood moves 5 a check toward 50, plus 15 for
 * home ground and 15 for open sky.
 */
class MoodsTest {

    private static final int GROUND = 63;
    private static final int FEET = GROUND + 1;
    private static final byte NO_SKY = 0;

    private ServerMock server;
    private WorldMock world;
    private BukkitHolders holders;
    private HusbandryCore core;
    private Moods moods;
    private long interval;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        var plugin = MockBukkit.createMockPlugin();
        holders = new BukkitHolders(new PdcTrees(plugin));
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(), CoreSettings.DEFAULT);
        moods = new Moods(PaperSupport.create(plugin).scheduling(), core.moods(), holders);
        interval = Ticks.of(core.moods().rules().checkInterval());
    }

    @AfterEach
    void tearDown() {
        core.close();
        MockBukkit.unmock();
    }

    @Test
    void aCowAloneOnGrassUnderOpenSkyFindsAllItLikes() {
        var cow = spawnOn(Material.GRASS_BLOCK, Cow.class);

        assertThat(moods.surroundings(cow)).isEqualTo(new Surroundings(true, true, 0));
    }

    @Test
    void aCowInABarnFindsNothingItLikes() {
        var cow = spawnOn(Material.STONE, Cow.class);
        ((BlockMock) world.getBlockAt(0, FEET, 0)).setLightFromSky(NO_SKY);

        assertThat(moods.surroundings(cow)).isEqualTo(new Surroundings(false, false, 0));
    }

    @Test
    void goatsAreAtHomeOnStoneAndRabbitsOnSand() {
        assertThat(moods.surroundings(spawnOn(Material.STONE, Goat.class)).homeGround()).isTrue();

        assertThat(moods.surroundings(spawnOn(Material.SAND, Rabbit.class)).homeGround()).isTrue();
        assertThat(moods.surroundings(spawnOn(Material.SAND, Cow.class)).homeGround()).isFalse();
    }

    @Test
    void aRabbitInALayerOfSnowIsAtHome() {
        var rabbit = spawnOn(Material.DIRT, Rabbit.class);
        world.getBlockAt(0, FEET, 0).setType(Material.SNOW);

        assertThat(moods.surroundings(rabbit).homeGround()).isTrue();
    }

    @Test
    void otherAnimalsNearbyCrowdItButNotThoseFarOffOrOnAnotherFloor() {
        var cow = spawnOn(Material.GRASS_BLOCK, Cow.class);
        for (int x : new int[] {-2, -1, 1, 2}) {
            world.spawn(new Location(world, x + 0.5, FEET, 2.5), Sheep.class);
        }
        world.spawn(new Location(world, 0.5, FEET, -1.5), Cow.class);
        world.spawn(new Location(world, 10.5, FEET, 0.5), Sheep.class);
        world.spawn(new Location(world, 0.5, FEET + 5, 0.5), Sheep.class);
        world.spawn(new Location(world, 1.5, FEET, 0.5), Zombie.class);

        assertThat(moods.surroundings(cow).neighbours()).isEqualTo(5);
    }

    @Test
    void anAnimalsMoodMovesAtEachCheckTheFirstWithinOneInterval() {
        var cow = spawnOn(Material.GRASS_BLOCK, Cow.class);
        moods.apply(cow);

        server.getScheduler().performTicks(interval);
        assertThat(mood(cow)).isEqualTo(new Mood(55));

        server.getScheduler().performTicks(interval);
        assertThat(mood(cow)).isEqualTo(new Mood(60));
    }

    @Test
    void anAnimalGetsItsChecksOnlyOnce() {
        var cow = spawnOn(Material.GRASS_BLOCK, Cow.class);
        moods.apply(cow);
        moods.apply(cow);

        server.getScheduler().performTicks(interval);

        assertThat(mood(cow)).isEqualTo(new Mood(55));
    }

    @Test
    void anAnimalStopsCheckingWhenItIsGone() {
        var cow = spawnOn(Material.GRASS_BLOCK, Cow.class);
        moods.apply(cow);

        cow.remove();
        server.getScheduler().performTicks(interval);

        assertThat(mood(cow)).isEqualTo(Mood.CALM);
    }

    private <T extends Animals> T spawnOn(Material ground, Class<T> kind) {
        world.getBlockAt(0, GROUND, 0).setType(ground);
        return world.spawn(new Location(world, 0.5, FEET, 0.5), kind);
    }

    private Mood mood(Animals animal) {
        return core.moods().find(holders.animal(animal));
    }
}
