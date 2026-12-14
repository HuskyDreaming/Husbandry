package com.huskydreaming.husbandry.spigot;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.effect.DoubleYolks;
import com.huskydreaming.husbandry.bukkit.server.ServerEvents;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import java.util.List;
import java.util.Locale;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Egg;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Sheep;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerEggThrowEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

class SpigotListenerTest {

    /** Every roll comes up: {@code nextDouble()} is always 0, and so is {@code nextInt}. */
    private static final RandomGenerator ALWAYS = () -> 0L;
    private static final String NAME = "Daisy";

    private ServerMock server;
    private WorldMock world;
    private BukkitHolders holders;
    private HusbandryCore core;
    private DoubleYolks doubleYolks;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        Plugin plugin = MockBukkit.createMockPlugin();
        holders = new BukkitHolders(new PdcTrees(plugin));
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(),
                CoreSettings.DEFAULT.withRandom(ALWAYS));
        doubleYolks = new DoubleYolks(plugin, new SpigotItemText(Locale.US));
        var events = new ServerEvents(core.livestock(), core.crops(), core.effects(), core.rareTraits(), doubleYolks,
                holders);
        server.getPluginManager().registerEvents(new SpigotListener(plugin, events), plugin);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        core.close();
        MockBukkit.unmock();
    }

    @Test
    void aShornSheepDropsTheWoolItsYieldSaysATickLater() {
        var sheep = spawn(Sheep.class);
        TestAnimals.track(holders, sheep, 5);

        shear(sheep);
        var falling = dropWool(sheep);
        server.getScheduler().performOneTick();

        assertThat(falling.isCancelled()).isTrue();
        assertThat(dropped(Material.WHITE_WOOL)).isEqualTo(3);
    }

    @Test
    void aGoldenFleeceGivesGoldEvenIfNoWoolWasCaught() {
        var sheep = spawn(Sheep.class);
        TestAnimals.track(holders, sheep, 3);
        TestAnimals.showRareTrait(holders, sheep);

        shear(sheep);
        server.getScheduler().performOneTick();

        assertThat(dropped(Material.GOLD_NUGGET)).isPositive();
    }

    @Test
    void woolASheepDropsWithoutBeingShornIsLeftAlone() {
        var sheep = spawn(Sheep.class);
        TestAnimals.track(holders, sheep, 5);

        var falling = dropWool(sheep);

        assertThat(falling.isCancelled()).isFalse();
    }

    @Test
    void aNameTagIsRecordedOnceTheAnimalHasTheName() {
        var pig = spawn(Pig.class);
        TestAnimals.track(holders, pig, 3);
        var tag = new ItemStack(Material.NAME_TAG);
        var meta = tag.getItemMeta();
        meta.displayName(Component.text(NAME));
        tag.setItemMeta(meta);
        player.getInventory().setItemInMainHand(tag);

        server.getPluginManager().callEvent(new PlayerInteractEntityEvent(player, pig, EquipmentSlot.HAND));
        pig.customName(Component.text(NAME));
        server.getScheduler().performOneTick();

        assertThat(core.studbook().find(pig.getUniqueId()).join())
                .hasValueSatisfying(entry -> assertThat(entry.name()).isEqualTo(NAME));
    }

    @Test
    void anythingElseUsedOnAnAnimalRecordsNoName() {
        var pig = spawn(Pig.class);
        TestAnimals.track(holders, pig, 3);
        player.getInventory().setItemInMainHand(new ItemStack(Material.NAME_TAG));

        server.getPluginManager().callEvent(new PlayerInteractEntityEvent(player, pig, EquipmentSlot.HAND));
        server.getScheduler().performOneTick();

        assertThat(core.studbook().find(pig.getUniqueId()).join()).isEmpty();
    }

    @Test
    void aThrownDoubleYolkedEggHatchesMoreChicks() {
        var marked = new ItemStack(Material.EGG);
        doubleYolks.mark(marked);
        var egg = spawn(Egg.class);
        egg.setItem(marked);
        var throwing = new PlayerEggThrowEvent(player, egg, false, (byte) 0, EntityType.CHICKEN);

        server.getPluginManager().callEvent(throwing);

        assertThat(throwing.isHatching()).isTrue();
        assertThat(throwing.getNumHatches()).isEqualTo((byte) 2);
    }

    private void shear(Sheep sheep) {
        server.getPluginManager().callEvent(new PlayerShearEntityEvent(player, sheep, new ItemStack(Material.SHEARS),
                EquipmentSlot.HAND, List.of()));
    }

    /** One wool falls from the sheep. The game drops nothing if something cancels it, so neither does this. */
    private EntityDropItemEvent dropWool(Sheep sheep) {
        var wool = world.dropItem(sheep.getLocation(), new ItemStack(Material.WHITE_WOOL));
        var falling = new EntityDropItemEvent(sheep, wool);
        server.getPluginManager().callEvent(falling);
        if (falling.isCancelled()) {
            wool.remove();
        }
        return falling;
    }

    private int dropped(Material type) {
        return world.getEntitiesByClass(Item.class).stream()
                .filter(Item::isValid)
                .map(Item::getItemStack)
                .filter(item -> item.getType() == type)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    private <T extends org.bukkit.entity.Entity> T spawn(Class<T> type) {
        return world.spawn(new Location(world, 0, 64, 0), type);
    }
}
