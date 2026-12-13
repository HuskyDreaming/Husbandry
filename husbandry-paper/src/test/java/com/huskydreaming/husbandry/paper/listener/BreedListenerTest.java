package com.huskydreaming.husbandry.paper.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.livestock.BredOrigin;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.paper.HusbandryPlugin;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.storage.PdcTrees;
import java.util.Set;
import org.bukkit.Location;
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
        var ewe = spawnSheep();
        var ram = spawnSheep();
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
    void aBirthAnotherPluginCancelledIsLeftAlone() {
        var ewe = spawnSheep();
        var ram = spawnSheep();
        var lamb = spawnSheep();
        var event = new EntityBreedEvent(lamb, ewe, ram, null, null, 0);
        event.setCancelled(true);

        server.getPluginManager().callEvent(event);

        assertThat(livestock.find(holders.animal(lamb))).isEmpty();
        assertThat(livestock.find(holders.animal(ewe))).isEmpty();
    }

    private Sheep spawnSheep() {
        return world.spawn(new Location(world, 0, 64, 0), Sheep.class);
    }
}
