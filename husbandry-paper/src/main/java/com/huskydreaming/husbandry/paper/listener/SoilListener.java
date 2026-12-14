package com.huskydreaming.husbandry.paper.listener;

import com.huskydreaming.husbandry.core.service.soil.SoilService;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import lombok.RequiredArgsConstructor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Bone meal spread on bare farmland enriches its soil. In vanilla, bone meal does nothing there, so nothing is lost.
 * Soil that is already as rich as it gets uses no bone meal.
 */
@RequiredArgsConstructor
public final class SoilListener implements Listener {

    /** How much bone meal enriching soil once uses. */
    private static final int BONE_MEAL_USED = 1;
    /** Green sparkles, as bone meal makes on a crop. */
    private static final int SPARKLES = 15;
    /** How far the sparkles spread from the middle of the farmland's top, across and up. */
    private static final double SPREAD_ACROSS = 0.3;
    private static final double SPREAD_UP = 0.1;
    /** From the middle of the farmland up to its top. */
    private static final double HALF_BLOCK = 0.5;
    private static final float VOLUME = 1;
    private static final float PITCH = 1;

    private final SoilService soil;
    private final PaperHolders holders;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBoneMeal(PlayerInteractEvent event) {
        var hand = event.getHand();
        var farmland = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || hand == null || farmland == null
                || farmland.getType() != Material.FARMLAND || !farmland.getRelative(BlockFace.UP).isEmpty()) {
            return;
        }
        var player = event.getPlayer();
        var inventory = player.getInventory();
        var boneMeal = inventory.getItem(hand);
        // A player with bone meal in both hands uses the main hand's; the off hand's click comes straight after.
        boolean mainHandFirst = hand == EquipmentSlot.OFF_HAND
                && inventory.getItemInMainHand().getType() == Material.BONE_MEAL;
        if (boneMeal.getType() != Material.BONE_MEAL || mainHandFirst
                || !soil.enrich(holders.soil(farmland), farmland.getWorld().getGameTime())) {
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            boneMeal.subtract(BONE_MEAL_USED);
            inventory.setItem(hand, boneMeal);
        }
        player.swingHand(hand);
        var top = farmland.getLocation().toCenterLocation().add(0, HALF_BLOCK, 0);
        farmland.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, top, SPARKLES, SPREAD_ACROSS, SPREAD_UP,
                SPREAD_ACROSS);
        farmland.getWorld().playSound(top, Sound.ITEM_BONE_MEAL_USE, SoundCategory.BLOCKS, VOLUME, PITCH);
    }
}
