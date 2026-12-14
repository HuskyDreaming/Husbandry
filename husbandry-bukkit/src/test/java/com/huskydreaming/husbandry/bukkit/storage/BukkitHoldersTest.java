package com.huskydreaming.husbandry.bukkit.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.core.format.LivestockFormat;
import com.huskydreaming.husbandry.core.repository.CropStrainRepository;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderCropStrainRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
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
import org.slf4j.helpers.NOPLogger;

/** The core repositories, storing real data on Paper's entities, chunks, blocks and items. */
class BukkitHoldersTest {

    private final SafeDecoder decoder = new SafeDecoder(NOPLogger.NOP_LOGGER);
    private final LivestockRepository livestock = new HolderLivestockRepository(decoder);
    private final SoilRepository soil = new HolderSoilRepository(decoder);
    private final CropStrainRepository strains = new HolderCropStrainRepository(decoder);

    private WorldMock world;
    private PdcTrees trees;
    private BukkitHolders holders;

    @BeforeEach
    void setUp() {
        var server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        trees = new PdcTrees(MockBukkit.createMockPlugin());
        holders = new BukkitHolders(trees);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void knowsAnAnimalsSpecies() {
        assertThat(holders.animal(spawnSheep()).species()).isEqualTo("sheep");
    }

    @Test
    void storesAnAnimalsDataOnTheAnimal() {
        var sheep = spawnSheep();
        var data = Samples.bramble().toBuilder().id(sheep.getUniqueId()).build();

        livestock.save(holders.animal(sheep), data);

        assertThat(livestock.find(holders.animal(sheep))).contains(data);
    }

    @Test
    void anotherPluginsValueUnderOurKeyCountsAsNoData() {
        var sheep = spawnSheep();
        var ourKey = trees.key(LivestockFormat.NAME);
        sheep.getPersistentDataContainer().set(ourKey, PersistentDataType.STRING, "not ours");

        assertThat(livestock.find(holders.animal(sheep))).isEmpty();
    }

    @Test
    void eachBlockOfFarmlandKeepsItsOwnSoil() {
        var farmed = new SoilPatch(60, "wheat", 24_000);
        var farmland = world.getBlockAt(1, 63, 1);

        soil.save(holders.soil(farmland), farmed);

        assertThat(soil.find(holders.soil(farmland))).isEqualTo(farmed);
        assertThat(soil.find(holders.soil(world.getBlockAt(2, 63, 1)))).isEqualTo(SoilPatch.UNTOUCHED);
    }

    @Test
    void aCropsStrainAndTheSoilUnderItAreKeptApart() {
        var farmland = world.getBlockAt(1, 63, 1);
        var crop = world.getBlockAt(1, 64, 1);
        var farmed = new SoilPatch(60, "wheat", 24_000);

        soil.save(holders.soil(farmland), farmed);
        strains.save(holders.crop(crop), Samples.wheat());

        assertThat(soil.find(holders.soil(farmland))).isEqualTo(farmed);
        assertThat(strains.find(holders.crop(crop))).contains(Samples.wheat());
        assertThat(strains.find(holders.crop(farmland))).isEmpty();
    }

    @Test
    void eachPlantedCropKeepsItsOwnStrain() {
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
        var seeds = ItemStack.of(Material.WHEAT_SEEDS, 16);

        strains.save(holders.seed(seeds), Samples.wheat());

        assertThat(strains.find(holders.seed(seeds))).contains(Samples.wheat());
        assertThat(strains.find(holders.seed(ItemStack.of(Material.WHEAT_SEEDS)))).isEmpty();
    }

    private Sheep spawnSheep() {
        return world.spawn(new Location(world, 0, 64, 0), Sheep.class);
    }
}
