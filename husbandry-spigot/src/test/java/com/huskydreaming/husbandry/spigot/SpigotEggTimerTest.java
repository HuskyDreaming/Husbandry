package com.huskydreaming.husbandry.spigot;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.entity.Chicken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

class SpigotEggTimerTest {

    /** Every roll comes up: {@code nextDouble()} is always 0. */
    private static final RandomGenerator ALWAYS = () -> 0L;
    private static final int VANILLA_TICKS = 6000;

    private WorldMock world;
    private BukkitHolders holders;
    private HusbandryCore core;
    private SpigotEggTimer timer;

    @BeforeEach
    void setUp() {
        var server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        holders = new BukkitHolders(new PdcTrees(MockBukkit.createMockPlugin()));
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(),
                CoreSettings.DEFAULT.withRandom(ALWAYS));
        timer = new SpigotEggTimer(core.effects());
    }

    @AfterEach
    void tearDown() {
        core.close();
        MockBukkit.unmock();
    }

    @Test
    void aFastLayingHenSometimesLaysTwoEggsAtOnce() {
        var hen = hen(5);

        assertThat(timer.laid(hen, holders.animal(hen), 1)).isEqualTo(2);
    }

    @Test
    void aSlowLayingHenSometimesLaysNone() {
        var hen = hen(1);

        assertThat(timer.laid(hen, holders.animal(hen), 1)).isEqualTo(1);
        core.close();
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(),
                CoreSettings.DEFAULT.withRandom(() -> -1L));

        assertThat(new SpigotEggTimer(core.effects()).laid(hen, holders.animal(hen), 1)).isZero();
    }

    @Test
    void neverTouchesTheEggTimerSpigotCantSet() {
        var rooster = hen(3);
        rooster.setEggLayTime(VANILLA_TICKS);

        timer.stop(rooster);
        timer.laid(rooster, holders.animal(rooster), 1);

        assertThat(rooster.getEggLayTime()).isEqualTo(VANILLA_TICKS);
    }

    private Chicken hen(int grade) {
        var hen = world.spawn(new Location(world, 0, 64, 0), Chicken.class);
        TestAnimals.track(holders, hen, grade);
        return hen;
    }
}
