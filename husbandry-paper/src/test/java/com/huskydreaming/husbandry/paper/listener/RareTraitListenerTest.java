package com.huskydreaming.husbandry.paper.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.destroystokyo.paper.event.entity.ThrownEggHatchEvent;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.paper.HusbandryPlugin;
import com.huskydreaming.husbandry.paper.TestAnimals;
import com.huskydreaming.husbandry.paper.effect.DoubleYolks;
import com.huskydreaming.husbandry.paper.effect.RichMilk;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.storage.PdcTrees;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Egg;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

class RareTraitListenerTest {

    /** Every roll comes up: {@code nextDouble()} is always 0, and so is {@code nextInt}. */
    private static final RandomGenerator ALWAYS = () -> 0L;

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private PaperHolders holders;
    private PlayerMock player;
    private HusbandryCore core;
    private RichMilk richMilk;
    private DoubleYolks doubleYolks;
    private RareTraitListener listener;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new PaperHolders(new PdcTrees(plugin));
        player = server.addPlayer();
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(),
                CoreSettings.DEFAULT.withRandom(ALWAYS));
        richMilk = new RichMilk(core.rareTraits());
        doubleYolks = new DoubleYolks(plugin);
        listener = new RareTraitListener(core.rareTraits(), richMilk, doubleYolks, holders);
    }

    @AfterEach
    void tearDown() {
        core.close();
        MockBukkit.unmock();
    }

    @Test
    void shearingAGoldenFleeceSometimesGivesGoldNuggetsToo() {
        var sheep = showing(Sheep.class);
        var shearing = shear(sheep);

        listener.onShear(shearing);

        assertThat(shearing.getDrops()).extracting(ItemStack::getType)
                .containsExactly(Material.WHITE_WOOL, Material.GOLD_NUGGET);
    }

    @Test
    void anOrdinarySheepGivesOnlyWool() {
        var sheep = spawn(Sheep.class);
        TestAnimals.track(holders, sheep, 3);
        var shearing = shear(sheep);

        listener.onShear(shearing);

        assertThat(shearing.getDrops()).extracting(ItemStack::getType).containsExactly(Material.WHITE_WOOL);
    }

    @Test
    void aDoubleYolkedHenLaysMarkedEggsSometimesTwoAtATime() {
        var hen = showing(Chicken.class);
        var laying = lay(hen);

        listener.onLay(laying);

        var eggs = laying.getItemDrop().getItemStack();
        assertThat(eggs.getAmount()).isEqualTo(2);
        assertThat(doubleYolks.isDoubleYolked(eggs)).isTrue();
    }

    @Test
    void anOrdinaryHensEggsAreOrdinary() {
        var hen = spawn(Chicken.class);
        TestAnimals.track(holders, hen, 3);
        var laying = lay(hen);

        listener.onLay(laying);

        var eggs = laying.getItemDrop().getItemStack();
        assertThat(eggs.getAmount()).isOne();
        assertThat(doubleYolks.isDoubleYolked(eggs)).isFalse();
    }

    @Test
    void aDoubleYolkedEggHatchesMoreChicks() {
        var marked = ItemStack.of(Material.EGG);
        doubleYolks.mark(marked);
        var egg = spawn(Egg.class);
        egg.setItem(marked);
        var hatching = new ThrownEggHatchEvent(egg, false, (byte) 0, EntityType.CHICKEN);

        listener.onHatch(hatching);

        assertThat(hatching.isHatching()).isTrue();
        assertThat(hatching.getNumHatches()).isEqualTo((byte) 2);
    }

    @Test
    void anOrdinaryEggHatchesAsInVanilla() {
        var egg = spawn(Egg.class);
        egg.setItem(ItemStack.of(Material.EGG));
        var hatching = new ThrownEggHatchEvent(egg, false, (byte) 0, EntityType.CHICKEN);

        listener.onHatch(hatching);

        assertThat(hatching.isHatching()).isFalse();
    }

    @Test
    void aLuckyRabbitOftenDropsItsFootWhenAPlayerKillsIt() {
        var rabbit = showing(Rabbit.class);
        rabbit.setKiller(player);
        var death = death(rabbit);

        listener.onDeath(death);

        assertThat(death.getDrops()).extracting(ItemStack::getType).contains(Material.RABBIT_FOOT);
    }

    @Test
    void aLuckyRabbitThatDiesWithoutAPlayerDropsNoFoot() {
        var rabbit = showing(Rabbit.class);
        var death = death(rabbit);

        listener.onDeath(death);

        assertThat(death.getDrops()).extracting(ItemStack::getType).doesNotContain(Material.RABBIT_FOOT);
    }

    @Test
    void milkingACowWithRichMilkFillsTheBucketWithRichMilk() {
        var cow = showing(Cow.class);

        assertThat(RichMilk.isRichMilk(milk(cow))).isTrue();
    }

    @Test
    void anOrdinaryCowGivesOrdinaryMilk() {
        var cow = spawn(Cow.class);
        TestAnimals.track(holders, cow, 3);

        var milk = milk(cow);

        assertThat(milk.getType()).isEqualTo(Material.MILK_BUCKET);
        assertThat(RichMilk.isRichMilk(milk)).isFalse();
    }

    @Test
    void richMilkIsMilkThatFillsHunger() {
        var milk = richMilk.create();

        assertThat(milk.getType()).isEqualTo(Material.MILK_BUCKET);
        assertThat(RichMilk.isRichMilk(milk)).isTrue();
    }

    @Test
    void aSureFootedGoatTakesNoFallDamage() {
        var goat = showing(Goat.class);
        var fall = fall(goat);

        listener.onFall(fall);

        assertThat(fall.isCancelled()).isTrue();
    }

    @Test
    void anOrdinaryGoatTakesFallDamage() {
        var goat = spawn(Goat.class);
        TestAnimals.track(holders, goat, 3);
        var fall = fall(goat);

        listener.onFall(fall);

        assertThat(fall.isCancelled()).isFalse();
    }

    private <T extends Entity> T showing(Class<T> type) {
        var animal = spawn(type);
        TestAnimals.track(holders, animal, 3);
        TestAnimals.showRareTrait(holders, animal);
        return animal;
    }

    private <T extends Entity> T spawn(Class<T> type) {
        return world.spawn(new Location(world, 0, 64, 0), type);
    }

    private PlayerShearEntityEvent shear(Sheep sheep) {
        return new PlayerShearEntityEvent(player, sheep, ItemStack.of(Material.SHEARS), EquipmentSlot.HAND,
                List.of(ItemStack.of(Material.WHITE_WOOL)));
    }

    private EntityDropItemEvent lay(Chicken hen) {
        return new EntityDropItemEvent(hen, world.dropItem(hen.getLocation(), ItemStack.of(Material.EGG)));
    }

    private EntityDeathEvent death(Rabbit rabbit) {
        return new EntityDeathEvent(rabbit, DamageSource.builder(DamageType.GENERIC).build(),
                new ArrayList<>(List.of(ItemStack.of(Material.RABBIT_HIDE))));
    }

    /** Paper marks every constructor of this event for removal, as only the server should make one. */
    @SuppressWarnings("removal")
    private EntityDamageEvent fall(Goat goat) {
        return new EntityDamageEvent(goat, EntityDamageEvent.DamageCause.FALL,
                DamageSource.builder(DamageType.FALL).build(), 5.0);
    }

    /** Milks the cow as the game does: the click, then the game filling the bucket. */
    private ItemStack milk(Cow cow) {
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BUCKET));
        listener.onMilking(new PlayerInteractEntityEvent(player, cow, EquipmentSlot.HAND));
        var block = cow.getLocation().getBlock();
        var filling = new PlayerBucketFillEvent(player, block, block, BlockFace.UP, Material.BUCKET,
                ItemStack.of(Material.MILK_BUCKET), EquipmentSlot.HAND);
        listener.onBucketFill(filling);
        return filling.getItemStack();
    }
}
