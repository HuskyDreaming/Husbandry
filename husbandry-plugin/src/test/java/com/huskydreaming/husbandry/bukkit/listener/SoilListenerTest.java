package com.huskydreaming.husbandry.bukkit.listener;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.api.model.soil.SoilPatch;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.storage.PdcTrees;
import com.huskydreaming.husbandry.core.CoreSettings;
import com.huskydreaming.husbandry.core.HusbandryCore;
import com.huskydreaming.husbandry.core.database.Database;
import com.huskydreaming.husbandry.core.repository.SoilRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderSoilRepository;
import com.huskydreaming.husbandry.core.service.soil.SoilService;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import com.huskydreaming.husbandry.plugin.HusbandryPlugin;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.slf4j.helpers.NOPLogger;

/** With the default rules, one bone meal adds 10 fertility. */
class SoilListenerTest {

    private static final int GROUND = 63;
    private static final long NOW = 240_000;
    private static final int BONE_MEAL = 3;

    private final SoilRepository soils = new HolderSoilRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));
    private WorldMock world;
    private BukkitHolders holders;
    private PlayerMock player;
    private HusbandryCore core;
    private SoilService soil;
    private SoilListener listener;

    @BeforeEach
    void setUp() {
        var server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        world.setGameTime(NOW);
        var plugin = MockBukkit.load(HusbandryPlugin.class);
        holders = new BukkitHolders(new PdcTrees(plugin));
        player = server.addPlayer();
        player.setGameMode(GameMode.SURVIVAL);
        core = new HusbandryCore(NOPLogger.NOP_LOGGER, Runnable::run, Database.inMemory(), CoreSettings.DEFAULT);
        soil = core.soil();
        listener = new SoilListener(soil, holders);
    }

    @AfterEach
    void tearDown() {
        core.close();
        MockBukkit.unmock();
    }

    @Test
    void boneMealOnWornFarmlandEnrichesItAndIsUsed() {
        var farmland = farmland(50);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));

        spread(farmland, EquipmentSlot.HAND);

        assertThat(fertility(farmland)).isEqualTo(60);
        assertThat(player.getInventory().getItemInMainHand().getAmount()).isEqualTo(BONE_MEAL - 1);
    }

    @Test
    void boneMealOnRichFarmlandIsntUsed() {
        var farmland = farmland(SoilPatch.MAX_FERTILITY);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));

        spread(farmland, EquipmentSlot.HAND);

        assertThat(player.getInventory().getItemInMainHand().getAmount()).isEqualTo(BONE_MEAL);
    }

    @Test
    void boneMealOnFarmlandWithACropOnItIsntSpreadOnTheSoil() {
        var farmland = farmland(50);
        farmland.getRelative(BlockFace.UP).setType(Material.WHEAT);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));

        spread(farmland, EquipmentSlot.HAND);

        assertThat(fertility(farmland)).isEqualTo(50);
        assertThat(player.getInventory().getItemInMainHand().getAmount()).isEqualTo(BONE_MEAL);
    }

    @Test
    void inCreativeBoneMealIsntUsedUp() {
        var farmland = farmland(50);
        player.setGameMode(GameMode.CREATIVE);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));

        spread(farmland, EquipmentSlot.HAND);

        assertThat(fertility(farmland)).isEqualTo(60);
        assertThat(player.getInventory().getItemInMainHand().getAmount()).isEqualTo(BONE_MEAL);
    }

    @Test
    void boneMealInTheOtherHandWorksToo() {
        var farmland = farmland(50);
        player.getInventory().setItemInOffHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));

        spread(farmland, EquipmentSlot.HAND);
        spread(farmland, EquipmentSlot.OFF_HAND);

        assertThat(fertility(farmland)).isEqualTo(60);
        assertThat(player.getInventory().getItemInOffHand().getAmount()).isEqualTo(BONE_MEAL - 1);
    }

    @Test
    void withBoneMealInBothHandsOneClickUsesOnlyTheMainHands() {
        var farmland = farmland(50);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));
        player.getInventory().setItemInOffHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));

        spread(farmland, EquipmentSlot.HAND);
        spread(farmland, EquipmentSlot.OFF_HAND);

        assertThat(fertility(farmland)).isEqualTo(60);
        assertThat(player.getInventory().getItemInMainHand().getAmount()).isEqualTo(BONE_MEAL - 1);
        assertThat(player.getInventory().getItemInOffHand().getAmount()).isEqualTo(BONE_MEAL);
    }

    @Test
    void otherItemsDoNothingToSoil() {
        var farmland = farmland(50);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.WHEAT_SEEDS, BONE_MEAL));

        spread(farmland, EquipmentSlot.HAND);

        assertThat(fertility(farmland)).isEqualTo(50);
    }

    @Test
    void boneMealOnOtherBlocksLeavesNoSoil() {
        var dirt = world.getBlockAt(0, GROUND, 0);
        dirt.setType(Material.DIRT);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.BONE_MEAL, BONE_MEAL));

        spread(dirt, EquipmentSlot.HAND);

        assertThat(soils.find(holders.soil(dirt))).isEqualTo(SoilPatch.UNTOUCHED);
        assertThat(player.getInventory().getItemInMainHand().getAmount()).isEqualTo(BONE_MEAL);
    }

    /** Bare farmland whose soil has this fertility, its last crop wheat. */
    private Block farmland(int fertility) {
        var farmland = world.getBlockAt(0, GROUND, 0);
        farmland.setType(Material.FARMLAND);
        soils.save(holders.soil(farmland), new SoilPatch(fertility, "wheat", NOW));
        return farmland;
    }

    /** The player right-clicking the block with what is in this hand. */
    private void spread(Block block, EquipmentSlot hand) {
        var item = player.getInventory().getItem(hand);
        listener.onBoneMeal(new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, item, block, BlockFace.UP, hand));
    }

    private int fertility(Block farmland) {
        return soil.find(holders.soil(farmland), NOW).fertility();
    }
}
