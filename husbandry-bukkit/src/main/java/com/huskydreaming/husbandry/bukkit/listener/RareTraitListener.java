package com.huskydreaming.husbandry.bukkit.listener;

import com.huskydreaming.husbandry.bukkit.effect.DoubleYolks;
import com.huskydreaming.husbandry.bukkit.effect.RichMilk;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.effect.RareTraitService;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Goat;
import org.bukkit.entity.Rabbit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Gives the rare traits their effects as animals lay, die, are milked or fall: double-yolked eggs, a rabbit's foot from
 * a lucky one, rich milk, and no fall damage for a sure-footed goat. What animals with a rare trait do on their own is
 * in {@link com.huskydreaming.husbandry.bukkit.effect.RareTraitRoutines}. A golden fleece's gold and a double-yolked
 * egg's chicks are in {@link com.huskydreaming.husbandry.bukkit.server.ServerEvents}, as each kind of server reports
 * shearing and eggs hatching its own way.
 */
@RequiredArgsConstructor
public final class RareTraitListener implements Listener {

    /** A hen with the double yolk lays one egg more, when it lays two at once. */
    private static final int EXTRA_EGG = 1;

    private final RareTraitService rareTraits;
    private final RichMilk richMilk;
    private final DoubleYolks doubleYolks;
    private final BukkitHolders holders;
    /** Players milking a cow with rich milk, from their click until the game fills their bucket a moment later. */
    private final Set<UUID> milkingRichMilk = ConcurrentHashMap.newKeySet();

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

    /** Like vanilla's rabbit's foot, a lucky one only drops when a player kills a grown rabbit. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Rabbit rabbit) || rabbit.getKiller() == null || !rabbit.isAdult()) {
            return;
        }
        var drops = event.getDrops();
        if (drops.stream().noneMatch(drop -> drop.getType() == Material.RABBIT_FOOT)
                && rareTraits.dropsLuckyFoot(holders.animal(rabbit))) {
            drops.add(new ItemStack(Material.RABBIT_FOOT));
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
}
