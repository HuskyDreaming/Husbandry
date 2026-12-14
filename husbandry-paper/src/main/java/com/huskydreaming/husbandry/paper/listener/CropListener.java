package com.huskydreaming.husbandry.paper.listener;

import com.destroystokyo.paper.event.block.BlockDestroyEvent;
import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.core.service.crop.CropService;
import com.huskydreaming.husbandry.core.service.soil.SoilService;
import com.huskydreaming.husbandry.paper.crop.CropType;
import com.huskydreaming.husbandry.paper.crop.StrainedSeeds;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;

/**
 * Carries crop strains from seeds to crops and back to seeds, and gives their star grades effect.
 *
 * <p>Planted seeds give the crop their strain. The first crop planted from a stack of ordinary seeds starts a new
 * strain, and the rest of the stack takes it on, so a field planted from one stack is one strain. When a player
 * harvests a ripe crop, its seeds are of its strain, or a cross with a crop of another strain growing beside it, and
 * its yield stars change how much it gives. Its growth stars change how fast it grows. Crops a player didn't plant,
 * such as a village's, have no strain and are left as in vanilla.
 *
 * <p>Every ripe crop a player harvests, with a strain or not, also wears out the soil of the farmland it grew in, and
 * worn soil gives smaller harvests.
 */
@RequiredArgsConstructor
public final class CropListener implements Listener {

    /** The crops that can pollinate a crop: the four beside it. */
    private static final List<BlockFace> BESIDE = List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH,
            BlockFace.WEST);
    /** Each time a crop grows, vanilla grows it this many stages. */
    private static final int VANILLA_STAGES = 1;

    private final Plugin plugin;
    private final CropService crops;
    private final SoilService soil;
    private final StrainedSeeds seeds;
    private final PaperHolders holders;

    /** Runs last, once nothing will stop the planting. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlant(BlockPlaceEvent event) {
        var block = event.getBlockPlaced();
        var type = CropType.ofBlock(block.getType());
        if (type.isEmpty()) {
            return;
        }
        var crop = type.get();
        var planted = holders.crop(block);
        var strain = seeds.strainOf(event.getItemInHand(), crop);
        if (strain.isPresent()) {
            crops.give(planted, strain.get());
            return;
        }
        var founded = crops.found(crop.id());
        crops.give(planted, founded);
        var player = event.getPlayer();
        var hand = event.getHand();
        int slot = player.getInventory().getHeldItemSlot();
        // The game uses up the seed after this event, and only if the stack is as it was before the event. So the rest
        // of the stack takes on the new strain a tick later.
        player.getScheduler().run(plugin, _ -> labelTheRest(player, hand, slot, crop, founded), null);
    }

    /** Makes a crop of a slow strain miss some of its growth, and a crop of a fast strain grow more at a time. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent event) {
        var block = event.getBlock();
        var type = CropType.ofBlock(block.getType());
        var newState = event.getNewState();
        if (type.isEmpty() || !(newState.getBlockData() instanceof Ageable grown)) {
            return;
        }
        var strain = crops.find(holders.crop(block), type.get().id());
        if (strain.isEmpty()) {
            return;
        }
        int stages = crops.growthStages(strain.get());
        if (stages < VANILLA_STAGES) {
            event.setCancelled(true);
        } else if (stages > VANILLA_STAGES) {
            grown.setAge(Math.min(grown.getMaximumAge(), grown.getAge() + stages - VANILLA_STAGES));
            newState.setBlockData(grown);
        }
    }

    /**
     * A player harvesting a crop: its seeds carry its strain, or a cross. A ripe one wears out its soil, and its yield
     * stars and its soil change how much it gives.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHarvest(BlockDropItemEvent event) {
        var state = event.getBlockState();
        var type = CropType.ofBlock(state.getType());
        if (type.isEmpty()) {
            return;
        }
        var crop = type.get();
        var block = event.getBlock();
        var planted = holders.crop(block);
        var strain = crops.find(planted, crop.id());
        crops.forget(planted);
        var items = event.getItems();
        boolean ripe = state.getBlockData() instanceof Ageable age && age.getAge() == age.getMaximumAge();
        if (ripe) {
            var farmland = holders.soil(block.getRelative(BlockFace.DOWN));
            double share = soil.harvest(farmland, crop.id(), block.getWorld().getGameTime());
            changeHarvest(items, crop, strain, share);
        }
        if (strain.isEmpty()) {
            return;
        }
        var seedStrain = ripe ? crops.seeds(strain.get(), strainsBeside(block, crop)) : strain.get();
        for (var item : items) {
            var stack = item.getItemStack();
            if (crop.isSeeds(stack.getType())) {
                seeds.label(stack, seedStrain);
                item.setItemStack(stack);
            }
        }
    }

    /** A break with no drops, such as in creative, gets no drop event to take the crop's strain away. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        var block = event.getBlock();
        if (CropType.ofBlock(block.getType()).isPresent()
                && (!event.isDropItems() || event.getPlayer().getGameMode() == GameMode.CREATIVE)) {
            crops.forget(holders.crop(block));
        }
    }

    /** A crop broken without a player, such as one knocked off trampled farmland. It drops ordinary seeds. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDestroy(BlockDestroyEvent event) {
        var block = event.getBlock();
        if (CropType.ofBlock(block.getType()).isPresent()) {
            crops.forget(holders.crop(block));
        }
    }

    /**
     * A villager harvesting or planting a crop. What a villager plants has no strain, so nothing left from an earlier
     * crop stays. A rabbit nibbling carrots leaves the same crop, and its strain with it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        var block = event.getBlock();
        var before = block.getType();
        var after = event.getTo();
        if (before != after && (CropType.ofBlock(before).isPresent() || CropType.ofBlock(after).isPresent())) {
            crops.forget(holders.crop(block));
        }
    }

    /** The strains of the crops of this kind beside it. On Folia, only those in this crop's region. */
    private List<CropStrain> strainsBeside(Block block, CropType crop) {
        var strains = new ArrayList<CropStrain>();
        for (var face : BESIDE) {
            var beside = block.getRelative(face);
            if (Bukkit.isOwnedByCurrentRegion(beside) && beside.getType() == crop.block()) {
                crops.find(holders.crop(beside), crop.id()).ifPresent(strains::add);
            }
        }
        return strains;
    }

    /**
     * Changes how much of the harvest a ripe crop drops, putting it all in one stack, or taking it all away. Seeds that
     * aren't also the harvest stay as they are.
     */
    private void changeHarvest(List<Item> items, CropType crop, Optional<CropStrain> strain, double soilShare) {
        var harvested = items.stream().filter(item -> item.getItemStack().getType() == crop.harvest()).toList();
        if (harvested.isEmpty()) {
            return;
        }
        int count = harvested.stream().mapToInt(item -> item.getItemStack().getAmount()).sum();
        int wanted = crops.harvest(strain, soilShare, count, crop.harvestIsSeeds());
        if (wanted == count) {
            return;
        }
        if (wanted <= 0) {
            items.removeAll(harvested);
            return;
        }
        var first = harvested.getFirst();
        var stack = first.getItemStack();
        stack.setAmount(Math.min(wanted, stack.getMaxStackSize()));
        first.setItemStack(stack);
        items.removeAll(harvested.subList(1, harvested.size()));
    }

    /** Gives what is left of a stack of ordinary seeds the strain its first crop started. */
    private void labelTheRest(Player player, EquipmentSlot hand, int slot, CropType crop, CropStrain strain) {
        var inventory = player.getInventory();
        var rest = hand == EquipmentSlot.HAND ? inventory.getItem(slot) : inventory.getItemInOffHand();
        if (rest == null || !crop.isSeeds(rest.getType()) || seeds.strainOf(rest, crop).isPresent()) {
            return;
        }
        seeds.label(rest, strain);
        if (hand == EquipmentSlot.HAND) {
            inventory.setItem(slot, rest);
        } else {
            inventory.setItemInOffHand(rest);
        }
    }
}
