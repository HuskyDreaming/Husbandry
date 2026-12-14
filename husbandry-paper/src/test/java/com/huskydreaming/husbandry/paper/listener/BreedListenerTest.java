package com.huskydreaming.husbandry.paper.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.service.effect.EffectRules;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.paper.HusbandryPlugin;
import com.huskydreaming.husbandry.paper.TestAnimals;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.storage.PdcTrees;
import java.util.Set;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Sheep;
import org.bukkit.event.entity.EntityBreedEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

/** Runs the real plugin and sends it breeding events, as the server would. */
class BreedListenerTest {

    private final LivestockRepository livestock = new HolderLivestockRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private PaperHolders holders;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new PaperHolders(new PdcTrees(plugin));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aLambGetsItsFamilyAndEveryoneIsRecorded() {
        var ewe = spawnSheep(Sex.FEMALE);
        var ram = spawnSheep(Sex.MALE);
        var lamb = spawnSheep();

        server.getPluginManager().callEvent(new EntityBreedEvent(lamb, ewe, ram, null, null, 0));

        var young = livestock.find(holders.animal(lamb)).orElseThrow();
        assertThat(young.origin()).isEqualTo(new BredOrigin(ewe.getUniqueId(), ram.getUniqueId(), Set.of()));
        assertThat(young.generation()).isEqualTo(1);
        assertThat(livestock.find(holders.animal(ewe)))
                .hasValueSatisfying(mother -> assertThat(mother.generation()).isZero());
        assertThat(SavedStudbook.stopAndRead(plugin, ewe.getUniqueId(), ram.getUniqueId(), lamb.getUniqueId()))
                .hasSize(3);
    }

    @Test
    void theEweIsTheMotherWhicheverWayRoundTheGameGivesThem() {
        var ewe = spawnSheep(Sex.FEMALE);
        var ram = spawnSheep(Sex.MALE);
        var lamb = spawnSheep();

        server.getPluginManager().callEvent(new EntityBreedEvent(lamb, ram, ewe, null, null, 0));

        assertThat(livestock.find(holders.animal(lamb)).orElseThrow().origin())
                .isEqualTo(new BredOrigin(ewe.getUniqueId(), ram.getUniqueId(), Set.of()));
    }

    @Test
    void twoRamsCantHaveYoungAndTheFarmerIsToldWhy() {
        var farmer = server.addPlayer();
        var ram = spawnSheep(Sex.MALE);
        var otherRam = spawnSheep(Sex.MALE);
        var lamb = spawnSheep();
        var lambsOwnGenes = TestAnimals.genes(holders, lamb);
        var event = new EntityBreedEvent(lamb, ram, otherRam, farmer, null, 0);

        server.getPluginManager().callEvent(event);
        server.getScheduler().performOneTick();

        assertThat(event.isCancelled()).isTrue();
        assertThat(TestAnimals.genes(holders, lamb)).isEqualTo(lambsOwnGenes);
        assertThat(PlainTextComponentSerializer.plainText().serialize(farmer.nextActionBar()))
                .isEqualTo("Two rams can't have young.");
        assertThat(SavedStudbook.stopAndRead(plugin, ram.getUniqueId(), otherRam.getUniqueId())).isEmpty();
    }

    @Test
    void twoHensCantHaveYoungEither() {
        var hen = world.spawn(new Location(world, 0, 64, 0), Chicken.class);
        var otherHen = world.spawn(new Location(world, 0, 64, 0), Chicken.class);
        TestAnimals.sex(holders, hen, Sex.FEMALE);
        TestAnimals.sex(holders, otherHen, Sex.FEMALE);
        var event = new EntityBreedEvent(world.spawn(new Location(world, 0, 64, 0), Chicken.class), hen, otherHen,
                null, null, 0);

        server.getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isTrue();
    }

    @Test
    void aBirthAnotherPluginCancelledIsLeftAlone() {
        var ewe = spawnSheep(Sex.FEMALE);
        var ram = spawnSheep(Sex.MALE);
        var lamb = spawnSheep();
        var lambsOwnGenes = TestAnimals.genes(holders, lamb);
        var event = new EntityBreedEvent(lamb, ewe, ram, null, null, 0);
        event.setCancelled(true);

        server.getPluginManager().callEvent(event);

        assertThat(TestAnimals.genes(holders, lamb)).isEqualTo(lambsOwnGenes);
        assertThat(SavedStudbook.stopAndRead(plugin, ewe.getUniqueId(), ram.getUniqueId(), lamb.getUniqueId()))
                .isEmpty();
    }

    @Test
    void bothParentsJoinTheStudbookWhenTheyHaveYoung() {
        var ewe = spawnSheep(Sex.FEMALE);
        var ram = spawnSheep(Sex.MALE);
        var lamb = spawnSheep();

        server.getPluginManager().callEvent(new EntityBreedEvent(lamb, ewe, ram, null, null, 0));

        assertThat(SavedStudbook.stopAndRead(plugin, ewe.getUniqueId(), ram.getUniqueId(), lamb.getUniqueId()))
                .containsOnlyKeys(ewe.getUniqueId(), ram.getUniqueId(), lamb.getUniqueId());
    }

    @Test
    void parentsWaitAsLongAsTheirFertilitySays() {
        var ewe = spawnSheep(Sex.FEMALE);
        var ram = spawnSheep(Sex.MALE);
        TestAnimals.track(holders, ewe, 5);
        TestAnimals.track(holders, ram, 1);
        TestAnimals.sex(holders, ram, Sex.MALE);
        // The game starts each parent's 5 minute cooldown right after the event.
        ewe.setAge(6000);
        ram.setAge(6000);

        server.getPluginManager().callEvent(new EntityBreedEvent(spawnSheep(), ewe, ram, null, null, 0));
        server.getScheduler().performOneTick();

        assertThat(ewe.getAge()).isEqualTo(3000);
        assertThat(ram.getAge()).isEqualTo(12000);
    }

    @Test
    void theWholeFamilyGetsItsSize() {
        var ewe = spawnSheep(Sex.FEMALE);
        var ram = spawnSheep(Sex.MALE);
        var lamb = spawnSheep();
        TestAnimals.canScale(ewe, ram, lamb);
        TestAnimals.track(holders, ewe, 5);
        TestAnimals.track(holders, ram, 1);
        TestAnimals.sex(holders, ram, Sex.MALE);

        server.getPluginManager().callEvent(new EntityBreedEvent(lamb, ewe, ram, null, null, 0));

        assertThat(TestAnimals.sizeModifier(plugin, ewe).getAmount()).isCloseTo(0.1, within(1e-9));
        assertThat(TestAnimals.sizeModifier(plugin, ram).getAmount()).isCloseTo(-0.15, within(1e-9));
        int lambGrade = TestAnimals.genes(holders, lamb).genome().gene(Trait.SIZE).orElseThrow().grade();
        double lambSize = EffectRules.DEFAULT.size(lambGrade);
        if (lambSize == 1.0) {
            assertThat(TestAnimals.sizeModifier(plugin, lamb)).isNull();
        } else {
            assertThat(TestAnimals.sizeModifier(plugin, lamb).getAmount()).isCloseTo(lambSize - 1, within(1e-9));
        }
    }

    private Sheep spawnSheep() {
        return world.spawn(new Location(world, 0, 64, 0), Sheep.class);
    }

    private Sheep spawnSheep(Sex sex) {
        var sheep = spawnSheep();
        TestAnimals.sex(holders, sheep, sex);
        return sheep;
    }
}
