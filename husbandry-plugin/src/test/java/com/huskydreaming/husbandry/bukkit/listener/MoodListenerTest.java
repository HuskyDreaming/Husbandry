package com.huskydreaming.husbandry.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.mood.Mood;
import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.repository.MoodRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderMoodRepository;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Cow;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityEnterLoveModeEvent;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

/**
 * Runs the real plugin and sends it animals going into love mode and being hurt, as the server would. With the default
 * rules, being fed by hand adds 10 and being hurt takes 15.
 */
class MoodListenerTest {

    private static final int LOVE_TICKS = 600;

    private final MoodRepository moods = new HolderMoodRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));

    private ServerMock server;
    private WorldMock world;
    private BukkitHolders holders;
    private PlayerMock farmer;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
        farmer = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void feedingAnAnimalByHandCheersItUpAndItBreeds() {
        var cow = cow();
        var event = love(cow, farmer);

        server.getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isFalse();
        assertThat(mood(cow)).isEqualTo(new Mood(60));
    }

    @Test
    void aMiserableAnimalEatsButWontBreedAndTheFarmerIsToldWhy() {
        var cow = cow(Mood.MIN_LEVEL);
        var event = love(cow, farmer);

        server.getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isTrue();
        assertThat(mood(cow)).isEqualTo(new Mood(10));
        assertThat(TestText.english(farmer.nextActionBar()))
                .isEqualTo("Too unhappy to breed. Room, grass, open sky and feeding cheer animals up.");
    }

    @Test
    void feedingAMiserableAnimalAgainCheersItEnoughToBreed() {
        var cow = cow(10);
        var event = love(cow, farmer);

        server.getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isFalse();
        assertThat(mood(cow)).isEqualTo(new Mood(20));
    }

    @Test
    void loveModeNobodyFedIsNoFeedingButAMiserableAnimalStillWontBreed() {
        var calm = cow();
        var miserable = cow(Mood.MIN_LEVEL);
        var calmLove = love(calm, null);
        var miserableLove = love(miserable, null);

        server.getPluginManager().callEvent(calmLove);
        server.getPluginManager().callEvent(miserableLove);

        assertThat(calmLove.isCancelled()).isFalse();
        assertThat(mood(calm)).isEqualTo(Mood.CALM);
        assertThat(miserableLove.isCancelled()).isTrue();
        assertThat(mood(miserable)).isEqualTo(new Mood(Mood.MIN_LEVEL));
    }

    @Test
    void loveModeAnotherPluginCalledOffIsNoFeeding() {
        var cow = cow();
        var event = love(cow, farmer);
        event.setCancelled(true);

        server.getPluginManager().callEvent(event);

        assertThat(mood(cow)).isEqualTo(Mood.CALM);
    }

    @Test
    void beingHurtUpsetsAnAnimal() {
        var cow = cow();

        server.getPluginManager().callEvent(hurt(cow, 2.0));

        assertThat(mood(cow)).isEqualTo(new Mood(35));
    }

    @Test
    void harmlessOrCalledOffDamageDoesNothing() {
        var cow = cow();
        var calledOff = hurt(cow, 2.0);
        calledOff.setCancelled(true);

        server.getPluginManager().callEvent(hurt(cow, 0.0));
        server.getPluginManager().callEvent(calledOff);

        assertThat(mood(cow)).isEqualTo(Mood.CALM);
    }

    private Cow cow() {
        return world.spawn(new Location(world, 0, 64, 0), Cow.class);
    }

    private Cow cow(int level) {
        var cow = cow();
        moods.save(holders.animal(cow), new Mood(level));
        return cow;
    }

    private Mood mood(Cow cow) {
        return moods.find(holders.animal(cow));
    }

    private static EntityEnterLoveModeEvent love(Cow cow, @Nullable HumanEntity feeder) {
        return new EntityEnterLoveModeEvent(cow, feeder, LOVE_TICKS);
    }

    /** Paper marks every constructor of this event for removal, as only the server should make one. */
    @SuppressWarnings("removal")
    private static EntityDamageEvent hurt(Cow cow, double damage) {
        return new EntityDamageEvent(cow, EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.GENERIC).build(), damage);
    }
}
