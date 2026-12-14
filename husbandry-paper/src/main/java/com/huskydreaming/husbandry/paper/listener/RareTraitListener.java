package com.huskydreaming.husbandry.paper.listener;

import com.destroystokyo.paper.event.entity.ThrownEggHatchEvent;
import com.huskydreaming.husbandry.core.service.effect.RareTraitService;
import com.huskydreaming.husbandry.paper.effect.DoubleYolks;
import com.huskydreaming.husbandry.paper.effect.RichMilk;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockShearEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Gives the rare traits their effects as animals are shorn, lay, die, are milked or fall: gold nuggets from a golden
 * fleece, double-yolked eggs, a rabbit's foot from a lucky one, rich milk, and no fall damage for a sure-footed goat.
 * What animals with a rare trait do on their own is in {@link com.huskydreaming.husbandry.paper.effect.RareTraitRoutines}.
 */
@RequiredArgsConstructor
public final class RareTraitListener implements Listener {

    /** A hen with the double yolk lays one egg more, when it lays two at once. */
    private static final int EXTRA_EGG = 1;

    private final RareTraitService rareTraits;
    private final RichMilk richMilk;
    private final DoubleYolks doubleYolks;
    private final PaperHolders holders;
    /** Players milking a cow with rich milk, from their click until the game fills their bucket a moment later. */
    private final Set<UUID> milkingRichMilk = ConcurrentHashMap.newKeySet();

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        event.setDrops(withGold(event.getEntity(), event.getDrops()));
    }

    /** A dispenser shearing a sheep. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShear(BlockShearEntityEvent event) {
        event.setDrops(withGold(event.getEntity(), event.getDrops()));
    }

    /** Runs after {@link ProduceListener}, so a rooster's egg is already called off. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLay(EntityDropItemEvent event) {
        var drop = event.getItemDrop();
        var eggs = drop.getItemStack();
        if (!(event.getEntity() instanceof Chicken hen) || !ProduceListener.EGGS.contains(eggs.getType())) {
            return;
        }
        var animal = holders.animal(hen);
        if (!rareTraits.laysDoubleYolks(animal)) {
            return;
        }
        doubleYolks.mark(eggs);
        if (rareTraits.laysTwoEggs(animal)) {
            eggs.setAmount(eggs.getAmount() + EXTRA_EGG);
        }
        drop.setItemStack(eggs);
    }

    /** A double-yolked egg, thrown by a player or a dispenser, landing. */
    @EventHandler
    public void onHatch(ThrownEggHatchEvent event) {
        if (!doubleYolks.isDoubleYolked(event.getEgg().getItem())) {
            return;
        }
        var hatching = rareTraits.hatches(event.isHatching());
        event.setHatching(hatching);
        if (hatching) {
            event.setNumHatches((byte) rareTraits.chicks(event.getNumHatches()));
        }
    }

    /** Like vanilla's rabbit's foot, a lucky one only drops when a player kills a grown rabbit. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Rabbit rabbit) || rabbit.getKiller() == null || !rabbit.isAdult()) {
            return;
        }
        var drops = event.getDrops();
        if (drops.stream().noneMatch(drop -> drop.getType() == Material.RABBIT_FOOT)
                && rareTraits.dropsLuckyFoot(holders.animal(rabbit))) {
            drops.add(ItemStack.of(Material.RABBIT_FOOT));
        }
    }

    /**
     * Runs last, once nothing will stop the milking, and notes a player milking a cow with rich milk. The game fills
     * the bucket straight after, on the same thread, in {@link #onBucketFill}.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onMilking(PlayerInteractEntityEvent event) {
        var player = event.getPlayer().getUniqueId();
        if (!event.isCancelled() && ProduceListener.isMilking(event)
                && rareTraits.givesRichMilk(holders.animal(event.getRightClicked()))) {
            milkingRichMilk.add(player);
        } else {
            milkingRichMilk.remove(player);
        }
    }

    /** Puts rich milk in the bucket the game is filling, if the player is milking a cow with rich milk. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onBucketFill(PlayerBucketFillEvent event) {
        var milkingRich = milkingRichMilk.remove(event.getPlayer().getUniqueId());
        var filled = event.getItemStack();
        if (milkingRich && !event.isCancelled() && filled != null && filled.getType() == Material.MILK_BUCKET) {
            event.setItemStack(richMilk.create());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL && event.getEntity() instanceof Goat goat
                && rareTraits.isSureFooted(holders.animal(goat))) {
            event.setCancelled(true);
        }
    }

    private List<ItemStack> withGold(Entity entity, List<ItemStack> drops) {
        if (!(entity instanceof Sheep)) {
            return drops;
        }
        var nuggets = rareTraits.goldNuggets(holders.animal(entity));
        if (nuggets == 0) {
            return drops;
        }
        var withGold = new ArrayList<>(drops);
        withGold.add(ItemStack.of(Material.GOLD_NUGGET, nuggets));
        return withGold;
    }
}
