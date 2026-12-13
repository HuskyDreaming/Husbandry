package com.huskydreaming.husbandry.paper.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.format.LivestockFormat;
import com.huskydreaming.husbandry.core.inject.CoreModule;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.paper.inject.PaperModule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Sheep;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The core repositories, storing real data on Paper's entities, chunks, blocks and items. */
class PaperHoldersTest {

    private WorldMock world;
    private Injector injector;
    private PaperHolders holders;

    @BeforeEach
    void setUp() {
        var server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        // The default stage builds singletons only when asked for, so these tests never open the database.
        injector = Guice.createInjector(new CoreModule(), new PaperModule(MockBukkit.createMockPlugin()));
        holders = injector.getInstance(PaperHolders.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void storesAnAnimalsDataOnTheAnimal() {
        var livestock = injector.getInstance(LivestockRepository.class);
        var sheep = spawnSheep();
        var data = Samples.bramble().toBuilder().id(sheep.getUniqueId()).build();

        livestock.save(holders.animal(sheep), data);

        assertThat(livestock.find(holders.animal(sheep))).contains(data);
    }

    @Test
    void anotherPluginsValueUnderOurKeyCountsAsNoData() {
        var livestock = injector.getInstance(LivestockRepository.class);
        var sheep = spawnSheep();
        var ourKey = injector.getInstance(PdcTrees.class).key(LivestockFormat.NAME);
        sheep.getPersistentDataContainer().set(ourKey, PersistentDataType.STRING, "not ours");

        assertThat(livestock.find(holders.animal(sheep))).isEmpty();
    }

    @Test
    void storesSoilOnTheChunk() {
        var soil = injector.getInstance(SoilRepository.class);
        var farmed = new SoilPatch(60, "wheat");

        soil.save(holders.chunk(world.getChunkAt(0, 0)), farmed);

        assertThat(soil.find(holders.chunk(world.getChunkAt(0, 0)))).isEqualTo(farmed);
        assertThat(soil.find(holders.chunk(world.getChunkAt(1, 0)))).isEqualTo(SoilPatch.UNTOUCHED);
    }

    @Test
    void eachPlantedCropKeepsItsOwnStrain() {
        var strains = injector.getInstance(CropStrainRepository.class);
        var wheat = world.getBlockAt(1, 64, 1);
        var carrots = world.getBlockAt(2, 64, 1);
        var nextChunkOver = world.getBlockAt(17, 64, 1);

        strains.save(holders.crop(wheat), Samples.wheat());
        strains.save(holders.crop(carrots), Samples.wheat().withCrop("carrots"));

        assertThat(strains.find(holders.crop(wheat))).contains(Samples.wheat());
        assertThat(strains.find(holders.crop(carrots))).contains(Samples.wheat().withCrop("carrots"));
        assertThat(strains.find(holders.crop(nextChunkOver))).isEmpty();
    }

    @Test
    void storesAStrainOnSeeds() {
        var strains = injector.getInstance(CropStrainRepository.class);
        var seeds = ItemStack.of(Material.WHEAT_SEEDS, 16);

        strains.save(holders.seed(seeds), Samples.wheat());

        assertThat(strains.find(holders.seed(seeds))).contains(Samples.wheat());
        assertThat(strains.find(holders.seed(ItemStack.of(Material.WHEAT_SEEDS)))).isEmpty();
    }

    private Sheep spawnSheep() {
        return world.spawn(new Location(world, 0, 64, 0), Sheep.class);
    }
}
