package com.huskydreaming.husbandry.bukkit.effect;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.bukkit.TestAnimals;
import com.huskydreaming.husbandry.bukkit.TestText;
import com.huskydreaming.husbandry.bukkit.listener.ProduceListener;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.paper.PaperEggTimer;
import com.huskydreaming.husbandry.paper.PaperSupport;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.random.RandomGenerator;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.event.block.BlockShearEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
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

class ProduceListenerTest {

    /** Every roll comes up. */
    private static final RandomGenerator ALWAYS = () -> 0L;

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private BukkitHolders holders;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aFiveStarSheepGivesTwoMoreWool() {
        var sheep = tracked(Sheep.class, 5);
        var event = new PlayerShearEntityEvent(player, sheep, ItemStack.of(Material.SHEARS), EquipmentSlot.HAND,
                List.of(ItemStack.of(Material.RED_WOOL), ItemStack.of(Material.RED_WOOL)));

        server.getPluginManager().callEvent(event);

        assertThat(count(event.getDrops(), Material.RED_WOOL)).isEqualTo(4);
        assertThat(event.getDrops()).allMatch(drop -> drop.getType() == Material.RED_WOOL);
    }

    @Test
    void aOneStarSheepStillGivesOneWool() {
        var sheep = tracked(Sheep.class, 1);
        var event = new PlayerShearEntityEvent(player, sheep, ItemStack.of(Material.SHEARS), EquipmentSlot.HAND,
                List.of(ItemStack.of(Material.WHITE_WOOL, 2)));

        server.getPluginManager().callEvent(event);

        assertThat(count(event.getDrops(), Material.WHITE_WOOL)).isEqualTo(1);
    }

    @Test
    void aDispenserShearingCountsToo() {
        var sheep = tracked(Sheep.class, 4);
        var event = new BlockShearEntityEvent(world.getBlockAt(0, 63, 0), sheep, ItemStack.of(Material.SHEARS),
                List.of(ItemStack.of(Material.WHITE_WOOL)));

        server.getPluginManager().callEvent(event);

        assertThat(count(event.getDrops(), Material.WHITE_WOOL)).isEqualTo(2);
    }

    @Test
    void anUntrackedSheepGivesVanillaWool() {
        var sheep = spawn(Sheep.class);
        TestAnimals.forget(holders, sheep);
        var drops = List.of(ItemStack.of(Material.WHITE_WOOL, 3));
        var event = new PlayerShearEntityEvent(player, sheep, ItemStack.of(Material.SHEARS), EquipmentSlot.HAND,
                drops);

        server.getPluginManager().callEvent(event);

        assertThat(event.getDrops()).isEqualTo(drops);
    }

    @Test
    void aFiveStarPigGivesMorePorkAndNothingElseChanges() {
        var pig = tracked(Pig.class, 5);
        var drops = drops(ItemStack.of(Material.COOKED_PORKCHOP, 2), ItemStack.of(Material.SADDLE));

        die(pig, drops);

        assertThat(count(drops, Material.COOKED_PORKCHOP)).isEqualTo(4);
        assertThat(count(drops, Material.SADDLE)).isEqualTo(1);
    }

    @Test
    void aOneStarRabbitKeepsItsOnlyMeat() {
        var rabbit = tracked(Rabbit.class, 1);
        var drops = drops(ItemStack.of(Material.RABBIT), ItemStack.of(Material.RABBIT_HIDE));

        die(rabbit, drops);

        assertThat(count(drops, Material.RABBIT)).isEqualTo(1);
        assertThat(count(drops, Material.RABBIT_HIDE)).isEqualTo(1);
    }

    @Test
    void aCowsYieldIsMilkSoItsBeefStaysVanilla() {
        var cow = tracked(Cow.class, 5);
        var drops = drops(ItemStack.of(Material.BEEF, 2));

        die(cow, drops);

        assertThat(count(drops, Material.BEEF)).isEqualTo(2);
    }

    @Test
    void aFiveStarChickenLaysSooner() {
        var chicken = tracked(Chicken.class, 5);

        lay(chicken, Material.BROWN_EGG);

        assertThat(chicken.getEggLayTime()).isEqualTo(3600);
    }

    @Test
    void aOneStarChickenLaysLater() {
        var chicken = tracked(Chicken.class, 1);

        lay(chicken, Material.EGG);

        assertThat(chicken.getEggLayTime()).isEqualTo(9000);
    }

    @Test
    void anUntrackedChickenLaysAsInVanilla() {
        var chicken = spawn(Chicken.class);
        TestAnimals.forget(holders, chicken);

        lay(chicken, Material.EGG);

        assertThat(chicken.getEggLayTime()).isEqualTo(6000);
    }

    @Test
    void aOneStarCowIsSometimesDry() {
        try (var core = coreRolling(ALWAYS)) {
            var listener = listener(core);
            var cow = tracked(Cow.class, 1);
            player.getInventory().setItemInMainHand(ItemStack.of(Material.BUCKET));
            var milking = new PlayerInteractEntityEvent(player, cow, EquipmentSlot.HAND);

            listener.onMilk(milking);

            assertThat(milking.isCancelled()).isTrue();
        }
    }

    @Test
    void aFiveStarCowSometimesFillsAnotherBucket() {
        try (var core = coreRolling(ALWAYS)) {
            var listener = listener(core);
            var cow = tracked(Cow.class, 5);
            player.getInventory().setItemInMainHand(ItemStack.of(Material.BUCKET, 2));
            var milking = new PlayerInteractEntityEvent(player, cow, EquipmentSlot.HAND);

            listener.onMilk(milking);
            listener.onMilked(milking);
            server.getScheduler().performOneTick();

            assertThat(milking.isCancelled()).isFalse();
            assertThat(count(Arrays.asList(player.getInventory().getContents()), Material.MILK_BUCKET)).isOne();
            assertThat(count(Arrays.asList(player.getInventory().getContents()), Material.BUCKET)).isOne();
        }
    }

    @Test
    void aCowWithRichMilkFillsItsExtraBucketWithRichMilkToo() {
        try (var core = coreRolling(ALWAYS)) {
            var richMilk = new RichMilk(core.rareTraits(), PaperSupport.create(plugin).itemText(Locale.ROOT));
            var rich = tracked(Cow.class, 5);
            TestAnimals.showRareTrait(holders, rich);
            var ordinary = tracked(Cow.class, 5);

            // ProduceListener puts this in the player's inventory. MockBukkit's inventories keep no item data, so the
            // bucket is checked here, before it goes in.
            assertThat(RichMilk.isRichMilk(richMilk.bucketFrom(holders.animal(rich)))).isTrue();
            assertThat(RichMilk.isRichMilk(richMilk.bucketFrom(holders.animal(ordinary)))).isFalse();
        }
    }

    @Test
    void creativePlayersAndCalvesAreLeftAlone() {
        try (var core = coreRolling(ALWAYS)) {
            var listener = listener(core);
            var calf = tracked(Cow.class, 1);
            calf.setBaby();
            player.getInventory().setItemInMainHand(ItemStack.of(Material.BUCKET, 2));
            var milkingCalf = new PlayerInteractEntityEvent(player, calf, EquipmentSlot.HAND);

            listener.onMilk(milkingCalf);

            assertThat(milkingCalf.isCancelled()).isFalse();

            player.setGameMode(GameMode.CREATIVE);
            listener.onMilked(new PlayerInteractEntityEvent(player, tracked(Cow.class, 5), EquipmentSlot.HAND));
            server.getScheduler().performOneTick();

            assertThat(count(Arrays.asList(player.getInventory().getContents()), Material.MILK_BUCKET)).isZero();
        }
    }

    @Test
    void aBullGivesNoMilkAndThePlayerIsToldWhy() {
        var bull = tracked(Cow.class, 5);
        TestAnimals.sex(holders, bull, Sex.MALE);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BUCKET));
        var milking = new PlayerInteractEntityEvent(player, bull, EquipmentSlot.HAND);

        server.getPluginManager().callEvent(milking);

        assertThat(milking.isCancelled()).isTrue();
        assertThat(TestText.english(player.nextActionBar()))
                .isEqualTo("Bulls don't give milk.");
    }

    @Test
    void aBillyGoatGivesNoMilkEither() {
        var billy = tracked(Goat.class, 3);
        TestAnimals.sex(holders, billy, Sex.MALE);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BUCKET));
        var milking = new PlayerInteractEntityEvent(player, billy, EquipmentSlot.HAND);

        server.getPluginManager().callEvent(milking);

        assertThat(milking.isCancelled()).isTrue();
        assertThat(TestText.english(player.nextActionBar()))
                .isEqualTo("Billy goats don't give milk.");
    }

    @Test
    void aThreeStarCowGivesMilk() {
        var cow = tracked(Cow.class, 3);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BUCKET));
        var milking = new PlayerInteractEntityEvent(player, cow, EquipmentSlot.HAND);

        server.getPluginManager().callEvent(milking);

        assertThat(milking.isCancelled()).isFalse();
    }

    @Test
    void aRoosterThatTriesToLayLaysNothingAndNeverTriesAgain() {
        var rooster = tracked(Chicken.class, 3);
        TestAnimals.sex(holders, rooster, Sex.MALE);
        var egg = new EntityDropItemEvent(rooster, world.dropItem(rooster.getLocation(), ItemStack.of(Material.EGG)));

        server.getPluginManager().callEvent(egg);
        rooster.setEggLayTime(6000);
        server.getScheduler().performOneTick();

        assertThat(egg.isCancelled()).isTrue();
        assertThat(rooster.getEggLayTime()).isEqualTo(PaperEggTimer.NEVER);
    }

    /** A core whose chances always come out as this generator says, for the plugin's own animals. */
    private static HusbandryCore coreRolling(RandomGenerator random) {
        return new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(),
                CoreSettings.DEFAULT.withRandom(random));
    }

    /** The listener as the plugin sets it up on Paper, but with this core. */
    private ProduceListener listener(HusbandryCore core) {
        var paper = PaperSupport.create(plugin);
        var laying = new Laying(core.effects(), paper.eggTimer(core.effects()), paper.scheduling(), holders);
        var richMilk = new RichMilk(core.rareTraits(), paper.itemText(Locale.ROOT));
        return new ProduceListener(core.effects(), laying, richMilk, paper.scheduling(), paper.messages(), holders);
    }

    private <T extends Entity> T tracked(Class<T> type, int grade) {
        var animal = spawn(type);
        TestAnimals.track(holders, animal, grade);
        return animal;
    }

    private <T extends Entity> T spawn(Class<T> type) {
        return world.spawn(new Location(world, 0, 64, 0), type);
    }

    private void die(org.bukkit.entity.LivingEntity animal, List<ItemStack> drops) {
        server.getPluginManager().callEvent(
                new EntityDeathEvent(animal, DamageSource.builder(DamageType.GENERIC).build(), drops));
    }

    /** The chicken lays an egg, and the game picks vanilla's time to its next one: 5 minutes. */
    private void lay(Chicken chicken, Material egg) {
        var dropped = world.dropItem(chicken.getLocation(), ItemStack.of(egg));
        server.getPluginManager().callEvent(new EntityDropItemEvent(chicken, dropped));
        chicken.setEggLayTime(6000);
        server.getScheduler().performOneTick();
    }

    private static List<ItemStack> drops(ItemStack... items) {
        return new ArrayList<>(List.of(items));
    }

    private static int count(List<ItemStack> items, Material type) {
        return items.stream()
                .filter(item -> item != null && item.getType() == type)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }
}
