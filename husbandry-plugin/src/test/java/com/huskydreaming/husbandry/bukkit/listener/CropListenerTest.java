package com.huskydreaming.husbandry.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.destroystokyo.paper.event.block.BlockDestroyEvent;
import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.bukkit.crop.CropType;
import com.huskydreaming.husbandry.bukkit.crop.StrainedSeeds;
import com.huskydreaming.husbandry.bukkit.effect.DoubleYolks;
import com.huskydreaming.husbandry.bukkit.server.ServerEvents;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.genetics.GeneticsRules;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.service.crop.CropService;
import com.huskydreaming.husbandry.core.service.soil.SoilService;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.paper.PaperListener;
import com.huskydreaming.husbandry.paper.PaperSupport;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Villager;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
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

class CropListenerTest {

    /** Every roll comes up and every uneven count rounds up. A cross takes the second copy of each gene. */
    private static final RandomGenerator ALWAYS = () -> 0L;
    /** No roll ever comes up, and every uneven count rounds down. */
    private static final RandomGenerator NEVER = () -> -1L;
    private static final GeneticsRules NO_MUTATIONS = new GeneticsRules(0, 0, 0, 0);
    private static final int GROUND = 63;
    private static final int YOUNG = 3;

    private ServerMock server;
    private WorldMock world;
    private HusbandryPlugin plugin;
    private BukkitHolders holders;
    private PlayerMock player;
    private final List<HusbandryCore> cores = new ArrayList<>();
    private CropService crops;
    private SoilService soil;
    private StrainedSeeds seeds;
    /** What the server's own events do, with the same core as the listener. */
    private ServerEvents events;
    private CropListener listener;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
        player = server.addPlayer();
        listener = listener(ALWAYS);
    }

    @AfterEach
    void tearDown() {
        cores.forEach(HusbandryCore::close);
        MockBukkit.unmock();
    }

    @Test
    void seedsOfAStrainGiveTheCropTheirStrain() {
        var strain = strain(CropType.WHEAT, 4, 2);
        var hand = labelled(Material.WHEAT_SEEDS, 10, strain);

        var crop = plant(0, CropType.WHEAT, hand);

        assertThat(strainOf(crop, CropType.WHEAT)).contains(strain);
    }

    @Test
    void theFirstCropFromOrdinarySeedsStartsAStrainTheRestOfTheStackTakesOn() {
        var hand = ItemStack.of(Material.WHEAT_SEEDS, 10);
        player.getInventory().setItemInMainHand(hand);

        var crop = plant(0, CropType.WHEAT, hand);
        server.getScheduler().performOneTick();

        var strain = strainOf(crop, CropType.WHEAT);
        assertThat(strain).isPresent();
        assertThat(seeds.strainOf(player.getInventory().getItemInMainHand(), CropType.WHEAT)).isEqualTo(strain);
    }

    @Test
    void ordinarySeedsInTheOtherHandTakeOnTheStrainToo() {
        var hand = ItemStack.of(Material.CARROT, 10);
        player.getInventory().setItemInOffHand(hand);

        var crop = plant(0, CropType.CARROTS, hand, EquipmentSlot.OFF_HAND);
        server.getScheduler().performOneTick();

        assertThat(seeds.strainOf(player.getInventory().getItemInOffHand(), CropType.CARROTS))
                .isEqualTo(strainOf(crop, CropType.CARROTS));
    }

    @Test
    void aRipeCropAmongItsOwnStrainGivesSeedsOfItsStrain() {
        var strain = strain(CropType.WHEAT, 3, 3);
        var crop = ripe(0, CropType.WHEAT, strain);
        ripe(1, CropType.WHEAT, strain);

        var drops = harvest(crop, ItemStack.of(Material.WHEAT), ItemStack.of(Material.WHEAT_SEEDS, 2));

        assertThat(seedStrains(drops, CropType.WHEAT)).containsExactly(Optional.of(strain));
        assertThat(count(drops, Material.WHEAT)).isOne();
    }

    @Test
    void aRipeCropBesideAnotherStrainGivesCrossedSeeds() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 5, 5));
        ripe(1, CropType.WHEAT, strain(CropType.WHEAT, 1, 1));

        var drops = harvest(crop, ItemStack.of(Material.WHEAT), ItemStack.of(Material.WHEAT_SEEDS, 2));

        var crossed = seedStrains(drops, CropType.WHEAT).getFirst().orElseThrow();
        assertThat(crossed.genome().gene(Trait.YIELD)).contains(GenePair.of(5, 1));
    }

    @Test
    void yieldStarsChangeTheHarvestButNotTheSeeds() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 5, 3));

        var drops = harvest(crop, ItemStack.of(Material.WHEAT, 2), ItemStack.of(Material.WHEAT_SEEDS, 2));

        assertThat(count(drops, Material.WHEAT)).isEqualTo(3);
        assertThat(count(drops, Material.WHEAT_SEEDS)).isEqualTo(2);
    }

    @Test
    void aCarrotHarvestIsItsSeedsSoAllOfItCarriesTheStrain() {
        var strain = strain(CropType.CARROTS, 5, 3);
        var crop = ripe(0, CropType.CARROTS, strain);

        var drops = harvest(crop, ItemStack.of(Material.CARROT), ItemStack.of(Material.CARROT));

        assertThat(count(drops, Material.CARROT)).isEqualTo(3);
        assertThat(seedStrains(drops, CropType.CARROTS)).containsOnly(Optional.of(strain));
    }

    @Test
    void harvestingARipeCropWearsItsSoil() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 3, 3));

        harvest(crop, ItemStack.of(Material.WHEAT), ItemStack.of(Material.WHEAT_SEEDS));

        assertThat(soilUnder(crop).fertility()).isEqualTo(96);
        assertThat(soilUnder(crop).findLastCrop()).contains(CropType.WHEAT.id());
    }

    @Test
    void anUnripeCropLeavesItsSoilAsItWas() {
        var crop = grown(0, CropType.WHEAT, YOUNG, strain(CropType.WHEAT, 3, 3));

        harvest(crop, ItemStack.of(Material.WHEAT_SEEDS));

        assertThat(soilUnder(crop).untouched()).isTrue();
    }

    @Test
    void aCropWithoutAStrainWearsItsSoilToo() {
        var crop = grown(0, CropType.WHEAT, maxAge(CropType.WHEAT), null);

        harvest(crop, ItemStack.of(Material.WHEAT), ItemStack.of(Material.WHEAT_SEEDS));

        assertThat(soilUnder(crop).fertility()).isEqualTo(96);
    }

    @Test
    void wornSoilHalvesTheHarvestButNotTheSeeds() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 3, 3));
        wornOut(crop);

        var drops = harvest(crop, ItemStack.of(Material.WHEAT, 4), ItemStack.of(Material.WHEAT_SEEDS, 2));

        assertThat(count(drops, Material.WHEAT)).isEqualTo(2);
        assertThat(count(drops, Material.WHEAT_SEEDS)).isEqualTo(2);
    }

    @Test
    void wheatInWornSoilCanGiveNoWheatButStillGivesItsSeeds() {
        listener = listener(NEVER);
        var strain = strain(CropType.WHEAT, 3, 3);
        var crop = ripe(0, CropType.WHEAT, strain);
        wornOut(crop);

        var drops = harvest(crop, ItemStack.of(Material.WHEAT), ItemStack.of(Material.WHEAT_SEEDS, 2));

        assertThat(count(drops, Material.WHEAT)).isZero();
        assertThat(count(drops, Material.WHEAT_SEEDS)).isEqualTo(2);
        assertThat(seedStrains(drops, CropType.WHEAT)).containsOnly(Optional.of(strain));
    }

    @Test
    void carrotsInWornSoilAlwaysLeaveOneToPlant() {
        listener = listener(NEVER);
        var crop = ripe(0, CropType.CARROTS, strain(CropType.CARROTS, 3, 3));
        wornOut(crop);

        var drops = harvest(crop, ItemStack.of(Material.CARROT));

        assertThat(count(drops, Material.CARROT)).isOne();
    }

    @Test
    void anUnripeCropGivesBackItsOwnStrainAsItIs() {
        var strain = strain(CropType.WHEAT, 5, 5);
        var crop = grown(0, CropType.WHEAT, YOUNG, strain);
        ripe(1, CropType.WHEAT, strain(CropType.WHEAT, 1, 1));

        var drops = harvest(crop, ItemStack.of(Material.WHEAT_SEEDS));

        assertThat(seedStrains(drops, CropType.WHEAT)).containsExactly(Optional.of(strain));
    }

    @Test
    void aHarvestedCropLeavesNoStrainBehind() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 3, 3));

        harvest(crop, ItemStack.of(Material.WHEAT_SEEDS));

        assertThat(strainOf(crop, CropType.WHEAT)).isEmpty();
    }

    @Test
    void aCropWithoutAStrainGivesOrdinarySeeds() {
        var crop = grown(0, CropType.WHEAT, maxAge(CropType.WHEAT), null);

        var drops = harvest(crop, ItemStack.of(Material.WHEAT, 2), ItemStack.of(Material.WHEAT_SEEDS, 2));

        assertThat(seedStrains(drops, CropType.WHEAT)).containsOnly(Optional.empty());
        assertThat(count(drops, Material.WHEAT)).isEqualTo(2);
        assertThat(drops).allSatisfy(item -> assertThat(item.getItemStack().lore()).isNull());
    }

    @Test
    void aFastStrainGrowsMoreAtATime() {
        var crop = grown(0, CropType.WHEAT, YOUNG, strain(CropType.WHEAT, 3, 5));

        var growing = grow(crop);

        assertThat(growing.isCancelled()).isFalse();
        assertThat(age(growing)).isEqualTo(YOUNG + 2);
    }

    @Test
    void growingNeverGoesPastRipe() {
        var crop = grown(0, CropType.WHEAT, maxAge(CropType.WHEAT) - 1, strain(CropType.WHEAT, 3, 5));

        assertThat(age(grow(crop))).isEqualTo(maxAge(CropType.WHEAT));
    }

    @Test
    void aSlowStrainSometimesMissesGrowing() {
        listener = listener(NEVER);
        var crop = grown(0, CropType.WHEAT, YOUNG, strain(CropType.WHEAT, 3, 1));

        assertThat(grow(crop).isCancelled()).isTrue();
    }

    @Test
    void aCropWithoutAStrainGrowsAsInVanilla() {
        var crop = grown(0, CropType.WHEAT, YOUNG, null);

        var growing = grow(crop);

        assertThat(growing.isCancelled()).isFalse();
        assertThat(age(growing)).isEqualTo(YOUNG + 1);
    }

    @Test
    void breakingACropInCreativeLeavesNoStrainBehind() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 3, 3));
        player.setGameMode(GameMode.CREATIVE);

        listener.onBreak(new BlockBreakEvent(crop, player));

        assertThat(strainOf(crop, CropType.WHEAT)).isEmpty();
    }

    @Test
    void breakingACropInSurvivalLeavesItsStrainForTheHarvest() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 3, 3));

        listener.onBreak(new BlockBreakEvent(crop, player));

        assertThat(strainOf(crop, CropType.WHEAT)).isPresent();
    }

    @Test
    void aCropKnockedOffItsFarmlandLeavesNoStrainBehind() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 3, 3));
        var air = Material.AIR.createBlockData();

        new PaperListener(events).onDestroy(new BlockDestroyEvent(crop, air, crop.getBlockData(), 0, true));

        assertThat(strainOf(crop, CropType.WHEAT)).isEmpty();
    }

    @Test
    void aVillagerHarvestingACropLeavesNoStrainBehind() {
        var crop = ripe(0, CropType.WHEAT, strain(CropType.WHEAT, 3, 3));
        var villager = world.spawn(crop.getLocation(), Villager.class);

        listener.onChange(new EntityChangeBlockEvent(villager, crop, Material.AIR.createBlockData()));

        assertThat(strainOf(crop, CropType.WHEAT)).isEmpty();
    }

    @Test
    void aRabbitNibblingCarrotsLeavesTheirStrain() {
        var crop = ripe(0, CropType.CARROTS, strain(CropType.CARROTS, 3, 3));
        var rabbit = world.spawn(crop.getLocation(), Rabbit.class);
        var nibbled = (Ageable) crop.getBlockData();
        nibbled.setAge(nibbled.getAge() - 1);

        listener.onChange(new EntityChangeBlockEvent(rabbit, crop, nibbled));

        assertThat(strainOf(crop, CropType.CARROTS)).isPresent();
    }

    /** The soil of the farmland under the crop, as it is now. */
    private SoilPatch soilUnder(Block crop) {
        return soil.find(holders.soil(crop.getRelative(BlockFace.DOWN)), world.getGameTime());
    }

    /** Wears the soil under the crop all the way out, its last crop wheat. */
    private void wornOut(Block crop) {
        var farmland = holders.soil(crop.getRelative(BlockFace.DOWN));
        new HolderSoilRepository(new SafeDecoder(NOPLogger.NOP_LOGGER))
                .save(farmland, new SoilPatch(SoilPatch.MIN_FERTILITY, CropType.WHEAT.id(), world.getGameTime()));
    }

    /** A listener whose core rolls with this randomness. */
    private CropListener listener(RandomGenerator random) {
        var core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(),
                CoreSettings.DEFAULT.withRandom(random).withGenetics(NO_MUTATIONS));
        cores.add(core);
        crops = core.crops();
        soil = core.soil();
        var paper = PaperSupport.create(plugin);
        var itemText = paper.itemText(Locale.ROOT);
        seeds = new StrainedSeeds(crops, holders, itemText);
        events = new ServerEvents(core.livestock(), crops, core.effects(), core.rareTraits(),
                new DoubleYolks(plugin, itemText), holders);
        return new CropListener(paper.scheduling(), crops, soil, seeds, holders);
    }

    private Block plant(int x, CropType crop, ItemStack hand) {
        return plant(x, crop, hand, EquipmentSlot.HAND);
    }

    /** Plants the crop on farmland as a player does: the block appears, then the game tells plugins. */
    private Block plant(int x, CropType crop, ItemStack hand, EquipmentSlot slot) {
        var farmland = farmland(x);
        var block = farmland.getRelative(0, 1, 0);
        var replaced = block.getState();
        block.setType(crop.block());
        listener.onPlant(new BlockPlaceEvent(block, replaced, farmland, hand, player, true, slot));
        return block;
    }

    private Block ripe(int x, CropType crop, CropStrain strain) {
        return grown(x, crop, maxAge(crop), strain);
    }

    /** A crop this many stages grown on farmland, of this strain or none. */
    private Block grown(int x, CropType crop, int age, CropStrain strain) {
        var block = farmland(x).getRelative(0, 1, 0);
        block.setType(crop.block());
        var data = (Ageable) block.getBlockData();
        data.setAge(age);
        block.setBlockData(data);
        if (strain != null) {
            crops.give(holders.crop(block), strain);
        }
        return block;
    }

    private Block farmland(int x) {
        var farmland = world.getBlockAt(x, GROUND, 0);
        farmland.setType(Material.FARMLAND);
        return farmland;
    }

    /** Breaks the crop as a player does: the block goes, then the game tells plugins what it drops. */
    private List<Item> harvest(Block crop, ItemStack... drops) {
        var state = stateOf(crop);
        crop.setType(Material.AIR);
        var items = new ArrayList<Item>(Arrays.stream(drops).map(drop -> world.dropItem(crop.getLocation(), drop))
                .toList());
        listener.onHarvest(new BlockDropItemEvent(crop, state, player, items));
        return items;
    }

    /** The crop growing one stage, as vanilla grows it. */
    private BlockGrowEvent grow(Block crop) {
        var newState = stateOf(crop);
        var data = (Ageable) newState.getBlockData();
        data.setAge(data.getAge() + 1);
        newState.setBlockData(data);
        var growing = new BlockGrowEvent(crop, newState);
        listener.onGrow(growing);
        return growing;
    }

    /** The crop's state, as the server gives it. MockBukkit's states start with the default data, so this copies it. */
    private static BlockState stateOf(Block crop) {
        var state = crop.getState();
        state.setBlockData(crop.getBlockData());
        return state;
    }

    private static int age(BlockGrowEvent growing) {
        return ((Ageable) growing.getNewState().getBlockData()).getAge();
    }

    private static int maxAge(CropType crop) {
        return ((Ageable) crop.block().createBlockData()).getMaximumAge();
    }

    private ItemStack labelled(Material material, int amount, CropStrain strain) {
        var stack = ItemStack.of(material, amount);
        seeds.label(stack, strain);
        return stack;
    }

    private Optional<CropStrain> strainOf(Block crop, CropType type) {
        return crops.find(holders.crop(crop), type.id());
    }

    /** The strain of each stack of seeds dropped. */
    private List<Optional<CropStrain>> seedStrains(List<Item> drops, CropType crop) {
        return drops.stream()
                .map(Item::getItemStack)
                .filter(stack -> crop.isSeeds(stack.getType()))
                .map(stack -> seeds.strainOf(stack, crop))
                .toList();
    }

    private static int count(List<Item> drops, Material material) {
        return drops.stream().map(Item::getItemStack).filter(stack -> stack.getType() == material)
                .mapToInt(ItemStack::getAmount).sum();
    }

    /** A strain with both copies of yield at one grade and both copies of growth at the other. */
    private static CropStrain strain(CropType crop, int yield, int growth) {
        return new CropStrain(crop.id(), Genome.builder()
                .trait(Trait.YIELD, GenePair.of(yield, yield))
                .trait(Trait.GROWTH, GenePair.of(growth, growth))
                .build());
    }
}
