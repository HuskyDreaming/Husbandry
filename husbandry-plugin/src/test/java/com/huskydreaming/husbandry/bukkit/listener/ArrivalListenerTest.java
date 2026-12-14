package com.huskydreaming.husbandry.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Origin;
import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.service.effect.EffectRules;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.paper.PaperEggTimer;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Villager;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

class ArrivalListenerTest {

    private final LivestockRepository livestock = new HolderLivestockRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private BukkitHolders holders;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
    }

    /** Starts Husbandry. Most tests start it first; one adds an animal before it starts. */
    private void start() {
        plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aSheepGetsItsGenesAndSizeAsItSpawns() {
        start();
        var sheep = world.spawn(here(), Sheep.class, TestAnimals::canScale);

        var genes = TestAnimals.genes(holders, sheep);
        assertThat(genes.origin()).isEqualTo(Origin.FOUNDER);
        assertSizeMatches(sheep, genes.genome().gene(Trait.SIZE).orElseThrow().grade());
    }

    @Test
    void aSheepHusbandryHasNeverSeenGetsItsGenesWhenItsChunkLoads() {
        start();
        var sheep = world.spawn(here(), Sheep.class, TestAnimals::canScale);
        TestAnimals.forget(holders, sheep);

        load(sheep);

        var genes = TestAnimals.genes(holders, sheep);
        assertSizeMatches(sheep, genes.genome().gene(Trait.SIZE).orElseThrow().grade());
    }

    @Test
    void anAnimalKeepsItsGenesEveryTimeItLoads() {
        start();
        var sheep = world.spawn(here(), Sheep.class, TestAnimals::canScale);
        var genes = TestAnimals.track(holders, sheep, 5);

        load(sheep);
        load(sheep);

        assertThat(TestAnimals.genes(holders, sheep)).isEqualTo(genes);
        assertThat(TestAnimals.sizeModifier(plugin, sheep).getAmount()).isCloseTo(0.1, within(1e-9));
    }

    @Test
    void aRoosterNeverLays() {
        start();
        var rooster = world.spawn(here(), Chicken.class);
        TestAnimals.sex(holders, rooster, Sex.MALE);
        rooster.setEggLayTime(6000);

        load(rooster);

        assertThat(rooster.getEggLayTime()).isEqualTo(PaperEggTimer.NEVER);
    }

    @Test
    void aHenKeepsLaying() {
        start();
        var hen = world.spawn(here(), Chicken.class);
        TestAnimals.sex(holders, hen, Sex.FEMALE);
        hen.setEggLayTime(6000);

        load(hen);

        assertThat(hen.getEggLayTime()).isEqualTo(6000);
    }

    @Test
    void aSpawnAnotherPluginCancelledIsLeftAlone() {
        start();
        var sheep = world.spawn(here(), Sheep.class);
        TestAnimals.forget(holders, sheep);
        var event = new CreatureSpawnEvent(sheep, CreatureSpawnEvent.SpawnReason.NATURAL);
        event.setCancelled(true);

        server.getPluginManager().callEvent(event);

        assertThat(livestock.find(holders.animal(sheep))).isEmpty();
    }

    @Test
    void animalsHusbandryDoesntKeepGetNoGenes() {
        start();
        var villager = world.spawn(here(), Villager.class);

        load(villager);

        assertThat(livestock.find(holders.animal(villager))).isEmpty();
    }

    @Test
    void aWildSheepIsNotWrittenToTheStudbook() {
        start();
        var sheep = world.spawn(here(), Sheep.class);
        load(sheep);

        assertThat(SavedStudbook.stopAndRead(plugin, sheep.getUniqueId())).isEmpty();
    }

    @Test
    void animalsAlreadyLoadedWhenHusbandryStartsGetTheirGenes() {
        var sheep = world.spawn(here(), Sheep.class, TestAnimals::canScale);

        start();

        var genes = TestAnimals.genes(holders, sheep);
        assertSizeMatches(sheep, genes.genome().gene(Trait.SIZE).orElseThrow().grade());
    }

    private void assertSizeMatches(Sheep sheep, int grade) {
        var size = EffectRules.DEFAULT.size(grade);
        if (size == 1.0) {
            assertThat(TestAnimals.sizeModifier(plugin, sheep)).isNull();
        } else {
            assertThat(TestAnimals.sizeModifier(plugin, sheep).getAmount()).isCloseTo(size - 1, within(1e-9));
        }
    }

    private Location here() {
        return new Location(world, 0, 64, 0);
    }

    private void load(Entity... entities) {
        server.getPluginManager().callEvent(
                new EntitiesLoadEvent(entities[0].getLocation().getChunk(), List.of(entities)));
    }
}
