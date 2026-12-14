package com.huskydreaming.husbandry.bukkit.listener;

import com.huskydreaming.husbandry.bukkit.effect.Drops;
import com.huskydreaming.husbandry.bukkit.effect.Laying;
import com.huskydreaming.husbandry.bukkit.effect.RichMilk;
import com.huskydreaming.husbandry.bukkit.server.Messages;
import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Gives animals' Yield trait its effect: the meat, eggs and milk they give. Their wool is in
 * {@link com.huskydreaming.husbandry.bukkit.server.ServerEvents#shorn}, as each kind of server reports shearing its own
 * way.
 */
@RequiredArgsConstructor
public final class ProduceListener implements Listener {

    private static final Map<EntityType, Set<Material>> MEAT = Map.of(
            EntityType.PIG, Set.of(Material.PORKCHOP, Material.COOKED_PORKCHOP),
            EntityType.RABBIT, Set.of(Material.RABBIT, Material.COOKED_RABBIT));
    static final Set<Material> EGGS = Set.of(Material.EGG, Material.BLUE_EGG, Material.BROWN_EGG);
    private static final Set<EntityType> MILKED = Set.of(EntityType.COW, EntityType.GOAT);

    private static final Component DRY = Text.of(TextKeys.MILKING_DRY);
    private static final Component EXTRA_MILK = Text.of(TextKeys.MILKING_EXTRA_BUCKET);

    private final EffectService effects;
    private final Laying laying;
    private final RichMilk richMilk;
    private final Scheduling scheduling;
    private final Messages messages;
    private final BukkitHolders holders;

    @EventHandler(ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        var meat = MEAT.get(event.getEntityType());
        if (meat == null) {
            return;
        }
        var animal = holders.animal(event.getEntity());
        var drops = Drops.recount(event.getDrops(), meat::contains, count -> effects.produce(animal, count));
        if (drops != event.getDrops()) {
            var copy = List.copyOf(drops);
            event.getDrops().clear();
            event.getDrops().addAll(copy);
        }
    }

    /** A chicken laying an egg: a rooster lays none, and a hen's Yield sets how often she lays (see {@link Laying}). */
    @EventHandler(ignoreCancelled = true)
    public void onLay(EntityDropItemEvent event) {
        var drop = event.getItemDrop();
        var eggs = drop.getItemStack();
        if (!(event.getEntity() instanceof Chicken chicken) || !EGGS.contains(eggs.getType())) {
            return;
        }
        int laid = laying.lay(chicken, eggs.getAmount());
        if (laid <= 0) {
            event.setCancelled(true);
        } else if (laid != eggs.getAmount()) {
            eggs.setAmount(laid);
            drop.setItemStack(eggs);
        }
    }

    /** Runs before the game milks the animal, so a male or a dry one gives nothing. */
    @EventHandler(ignoreCancelled = true)
    public void onMilk(PlayerInteractEntityEvent event) {
        if (!isMilking(event)) {
            return;
        }
        var animal = holders.animal(event.getRightClicked());
        if (!effects.givesMilkOrEggs(animal)) {
            event.setCancelled(true);
            messages.actionBar(event.getPlayer(), Text.of(TextKeys.maleGivesNoMilk(animal.species())));
        } else if (effects.milkRunsDry(animal)) {
            event.setCancelled(true);
            messages.actionBar(event.getPlayer(), DRY);
        }
    }

    /** Runs last, once nothing will stop the milking, and fills a second bucket after the game fills the first. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMilked(PlayerInteractEntityEvent event) {
        var player = event.getPlayer();
        if (!isMilking(event) || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        var animal = holders.animal(event.getRightClicked());
        if (effects.givesExtraMilk(animal)) {
            // Rich milk if the cow gives it, as the first bucket is.
            var milk = richMilk.bucketFrom(animal);
            scheduling.nextTick(player, () -> fillAnotherBucket(player, milk));
        }
    }

    static boolean isMilking(PlayerInteractEntityEvent event) {
        var animal = event.getRightClicked();
        return MILKED.contains(animal.getType())
                && !(animal instanceof Ageable young && !young.isAdult())
                && event.getPlayer().getInventory().getItem(event.getHand()).getType() == Material.BUCKET;
    }

    private void fillAnotherBucket(Player player, ItemStack milk) {
        var inventory = player.getInventory();
        if (!inventory.contains(Material.BUCKET)) {
            return;
        }
        inventory.removeItem(new ItemStack(Material.BUCKET));
        inventory.addItem(milk)
                .values()
                .forEach(full -> player.getWorld().dropItem(player.getLocation(), full));
        messages.actionBar(player, EXTRA_MILK);
    }
}
