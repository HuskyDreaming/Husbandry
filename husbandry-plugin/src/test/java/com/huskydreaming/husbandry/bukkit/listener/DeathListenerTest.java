package com.huskydreaming.husbandry.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.studbook.DeadStatus;
import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Sheep;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Runs the real plugin and kills sheep, as players and the world would. */
class DeathListenerTest {

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aDeathIsRecordedWithTheAnimalsName() {
        var sheep = world.spawn(new Location(world, 0, 64, 0), Sheep.class);
        sheep.customName(Component.text("Daisy"));

        sheep.setHealth(0);

        var daisy = SavedStudbook.stopAndRead(plugin, sheep.getUniqueId()).get(sheep.getUniqueId());
        assertThat(daisy.name()).isEqualTo("Daisy");
        assertThat(daisy.status()).isInstanceOfSatisfying(DeadStatus.class,
                dead -> assertThat(dead.cause()).isEqualTo(DeathCause.ENVIRONMENT));
    }

    @Test
    void aSheepAPlayerKilledIsRecordedThatWay() {
        var player = server.addPlayer();
        var sheep = sheepWithYoung();
        // MockBukkit's damage(amount, attacker) forgets the attacker when the damage kills, so this sends the death
        // the way Paper does, with the player as its cause.
        var killedByPlayer = DamageSource.builder(DamageType.PLAYER_ATTACK)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();

        server.getPluginManager().callEvent(new EntityDeathEvent(sheep, killedByPlayer, List.of()));

        var entry = SavedStudbook.stopAndRead(plugin, sheep.getUniqueId()).get(sheep.getUniqueId());
        assertThat(entry.status()).isInstanceOfSatisfying(DeadStatus.class,
                dead -> assertThat(dead.cause()).isEqualTo(DeathCause.PLAYER));
    }

    @Test
    void aWildSheepThatDiesLeavesNothingInTheStudbook() {
        var sheep = world.spawn(new Location(world, 0, 64, 0), Sheep.class);

        sheep.setHealth(0);

        assertThat(SavedStudbook.stopAndRead(plugin, sheep.getUniqueId())).isEmpty();
    }

    /** A sheep in the studbook, because it has had young. */
    private Sheep sheepWithYoung() {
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
}
