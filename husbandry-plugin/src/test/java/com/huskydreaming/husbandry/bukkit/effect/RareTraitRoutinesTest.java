package com.huskydreaming.husbandry.bukkit.effect;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.paper.PaperSupport;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Item;
import org.bukkit.entity.Pig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

class RareTraitRoutinesTest {

    /** Every roll comes up: a dig always finds treasure. */
    private static final RandomGenerator ALWAYS = () -> 0L;

    private ServerMock server;
    private WorldMock world;
    private BukkitHolders holders;
    private HusbandryCore core;
    private RareTraitRoutines routines;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(),
                CoreSettings.DEFAULT.withRandom(ALWAYS));
        routines = new RareTraitRoutines(PaperSupport.create(plugin).scheduling(), core.rareTraits(), holders);
    }

    @AfterEach
    void tearDown() {
        core.close();
        MockBukkit.unmock();
    }

    @Test
    void aPigWithTheTruffleSnoutDigsThingsUpFromDirt() {
        var pig = pigOn(Material.DIRT);
        routines.apply(pig, TestAnimals.showRareTrait(holders, pig));

        server.getScheduler().performTicks(Ticks.of(core.rareTraits().rules().digInterval()));

        assertThat(dropped()).containsExactly(Material.EMERALD);
    }

    @Test
    void aPigDigsNothingUpFromStone() {
        var pig = pigOn(Material.STONE);
        TestAnimals.showRareTrait(holders, pig);

        routines.dig(pig);

        assertThat(dropped()).isEmpty();
    }

    @Test
    void aPigletDoesntDig() {
        var piglet = pigOn(Material.DIRT);
        TestAnimals.showRareTrait(holders, piglet);
        piglet.setBaby();

        routines.dig(piglet);

        assertThat(dropped()).isEmpty();
    }

    @Test
    void anOrdinaryPigNeverStartsDigging() {
        var pig = pigOn(Material.DIRT);
        routines.apply(pig, TestAnimals.track(holders, pig, 3));

        server.getScheduler().performTicks(Ticks.of(core.rareTraits().rules().digInterval()) * 3);

        assertThat(dropped()).isEmpty();
    }

    @Test
    void aSureFootedGoatRegrowsItsHornsOneAtATime() {
        var goat = world.spawn(new Location(world, 0, 64, 0), Goat.class);
        TestAnimals.track(holders, goat, 3);
        goat.setLeftHorn(false);
        goat.setRightHorn(false);
        routines.apply(goat, TestAnimals.showRareTrait(holders, goat));
        var regrowth = Ticks.of(core.rareTraits().rules().hornRegrowth());

        server.getScheduler().performTicks(regrowth);

        assertThat(goat.hasLeftHorn()).isTrue();
        assertThat(goat.hasRightHorn()).isFalse();

        server.getScheduler().performTicks(regrowth);

        assertThat(goat.hasRightHorn()).isTrue();
    }

    @Test
    void anAnimalGetsItsRoutineOnlyOnce() {
        var pig = pigOn(Material.DIRT);
        var genes = TestAnimals.showRareTrait(holders, pig);
        routines.apply(pig, genes);
        routines.apply(pig, genes);

        server.getScheduler().performTicks(Ticks.of(core.rareTraits().rules().digInterval()));

        assertThat(dropped()).hasSize(1);
    }

    /**
     * A pig standing on this block. The game's dirt tag also has grass, podzol, mycelium, moss and mud, but MockBukkit's
     * copy of it has only dirt, coarse dirt and rooted dirt, so the tests dig in dirt.
     */
    private Pig pigOn(Material ground) {
        world.getBlockAt(0, 63, 0).setType(ground);
        var pig = world.spawn(new Location(world, 0.5, 64, 0.5), Pig.class);
        TestAnimals.track(holders, pig, 3);
        return pig;
    }

    private java.util.List<Material> dropped() {
        return world.getEntitiesByClass(Item.class).stream().map(item -> item.getItemStack().getType()).toList();
    }
}
