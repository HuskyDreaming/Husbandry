package com.huskydreaming.husbandry.plugin;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.listener.SavedStudbook;
import com.huskydreaming.husbandry.bukkit.server.ServerSupport;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.spigot.SpigotSupport;
import java.io.IOException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Sheep;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/**
 * Loads the plugin as Spigot does: from plugin.yml, and with Spigot's support. MockBukkit is Paper, which still has
 * Spigot's API, so the Spigot code runs on it as it would on Spigot.
 */
class SpigotPluginTest {

    private static final int VANILLA_TICKS = 6000;
    private static final String NAME = "Daisy";

    private ServerMock server;
    private WorldMock world;
    private OnSpigot plugin;
    private BukkitHolders holders;
    private PlayerMock player;

    /** The plugin, told it is on Spigot. */
    public static class OnSpigot extends HusbandryPlugin {

        @Override
        protected ServerSupport serverSupport() {
            return SpigotSupport.create(this);
        }
    }

    @BeforeEach
    void setUp() throws IOException {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        try (var pluginYml = getClass().getResourceAsStream("/plugin.yml")) {
            plugin = MockBukkit.loadWith(OnSpigot.class, pluginYml);
        }
        holders = new BukkitHolders(new PdcTrees(plugin));
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void startsAndStopsCleanly() {
        assertThat(plugin.isEnabled()).isTrue();

        server.getPluginManager().disablePlugin(plugin);

        assertThat(plugin.isEnabled()).isFalse();
    }

    @Test
    void aBullGivesNoMilkAndThePlayerIsToldWhy() {
        var bull = tracked(Cow.class, 3);
        TestAnimals.sex(holders, bull, Sex.MALE);
        player.getInventory().setItemInMainHand(new ItemStack(Material.BUCKET));
        var milking = new PlayerInteractEntityEvent(player, bull, EquipmentSlot.HAND);

        server.getPluginManager().callEvent(milking);

        assertThat(milking.isCancelled()).isTrue();
        // MockBukkit shows Spigot's action bar as chat.
        assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage()))
                .isEqualTo("Bulls don't give milk.");
    }

    @Test
    void aRoosterLaysNothingThoughItsEggTimerRunsOn() {
        var rooster = tracked(Chicken.class, 3);
        TestAnimals.sex(holders, rooster, Sex.MALE);
        rooster.setEggLayTime(VANILLA_TICKS);
        var egg = new EntityDropItemEvent(rooster, world.dropItem(rooster.getLocation(),
                new ItemStack(Material.EGG)));

        server.getPluginManager().callEvent(egg);
        server.getScheduler().performOneTick();

        assertThat(egg.isCancelled()).isTrue();
        assertThat(rooster.getEggLayTime()).isEqualTo(VANILLA_TICKS);
    }

    @Test
    void anAverageHenLaysAsInVanilla() {
        var hen = tracked(Chicken.class, 3);
        var egg = new EntityDropItemEvent(hen, world.dropItem(hen.getLocation(), new ItemStack(Material.EGG)));

        server.getPluginManager().callEvent(egg);

        assertThat(egg.isCancelled()).isFalse();
        assertThat(egg.getItemDrop().getItemStack().getAmount()).isOne();
    }

    @Test
    void aNameTagIsRecordedInTheStudbook() {
        var sheep = tracked(Sheep.class, 3);
        var tag = new ItemStack(Material.NAME_TAG);
        var meta = tag.getItemMeta();
        meta.displayName(Component.text(NAME));
        tag.setItemMeta(meta);
        player.getInventory().setItemInMainHand(tag);

        server.getPluginManager().callEvent(new PlayerInteractEntityEvent(player, sheep, EquipmentSlot.HAND));
        sheep.customName(Component.text(NAME));
        server.getScheduler().performOneTick();

        assertThat(SavedStudbook.stopAndRead(plugin, sheep.getUniqueId()).get(sheep.getUniqueId()).name())
                .isEqualTo(NAME);
    }

    private <T extends Entity> T tracked(Class<T> type, int grade) {
        var animal = world.spawn(new Location(world, 0, 64, 0), type);
        TestAnimals.track(holders, animal, grade);
        return animal;
    }
}
