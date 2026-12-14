package com.huskydreaming.husbandry.paper.listener;

import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import com.huskydreaming.husbandry.paper.effect.Drops;
import com.huskydreaming.husbandry.paper.effect.Laying;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.text.AnimalNouns;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockShearEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Gives animals' Yield trait its effect: the wool, meat, eggs and milk they give. */
@RequiredArgsConstructor
public final class ProduceListener implements Listener {

    private static final Map<EntityType, Set<Material>> MEAT = Map.of(
            EntityType.PIG, Set.of(Material.PORKCHOP, Material.COOKED_PORKCHOP),
            EntityType.RABBIT, Set.of(Material.RABBIT, Material.COOKED_RABBIT));
    private static final Set<Material> EGGS = Set.of(Material.EGG, Material.BLUE_EGG, Material.BROWN_EGG);
    private static final Set<EntityType> MILKED = Set.of(EntityType.COW, EntityType.GOAT);

    private static final Component DRY = Component.text("No milk this time.", NamedTextColor.GRAY);
    private static final Component EXTRA_MILK = Component.text("An extra bucket of milk!", NamedTextColor.GOLD);

    private final Plugin plugin;
    private final EffectService effects;
    private final PaperHolders holders;

    @EventHandler(ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        event.setDrops(wool(event.getEntity(), event.getDrops()));
    }

    /** A dispenser shearing a sheep. */
    @EventHandler(ignoreCancelled = true)
    public void onShear(BlockShearEntityEvent event) {
        event.setDrops(wool(event.getEntity(), event.getDrops()));
    }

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

    /**
     * A chicken laying an egg. It picks the time to its next egg after this, so that time changes a tick later. Roosters
     * never get this far, as {@link Laying} stops their egg timer, but one whose timer something else set going lays
     * nothing.
     */
    @EventHandler(ignoreCancelled = true)
    public void onLay(EntityDropItemEvent event) {
        if (!(event.getEntity() instanceof Chicken chicken)
                || !EGGS.contains(event.getItemDrop().getItemStack().getType())) {
            return;
        }
        var animal = holders.animal(chicken);
        if (!effects.givesMilkOrEggs(animal)) {
            event.setCancelled(true);
            chicken.getScheduler().run(plugin, _ -> chicken.setEggLayTime(Laying.NEVER), null);
            return;
        }
        chicken.getScheduler().run(plugin, _ ->
                chicken.setEggLayTime(effects.eggTime(animal, chicken.getEggLayTime())), null);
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
            event.getPlayer().sendActionBar(Component.text(
                    capitalized(AnimalNouns.plural(animal.species(), Sex.MALE)) + " don't give milk.",
                    NamedTextColor.GRAY));
        } else if (effects.milkRunsDry(animal)) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(DRY);
        }
    }

    /** Runs last, once nothing will stop the milking, and fills a second bucket after the game fills the first. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMilked(PlayerInteractEntityEvent event) {
        var player = event.getPlayer();
        if (isMilking(event) && player.getGameMode() != GameMode.CREATIVE
                && effects.givesExtraMilk(holders.animal(event.getRightClicked()))) {
            player.getScheduler().run(plugin, _ -> fillAnotherBucket(player), null);
        }
    }

    private List<ItemStack> wool(Entity entity, List<ItemStack> drops) {
        if (!(entity instanceof Sheep)) {
            return drops;
        }
        var sheep = holders.animal(entity);
        return Drops.recount(drops, Tag.WOOL::isTagged, count -> effects.produce(sheep, count));
    }

    private static boolean isMilking(PlayerInteractEntityEvent event) {
        var animal = event.getRightClicked();
        return MILKED.contains(animal.getType())
                && !(animal instanceof Ageable young && !young.isAdult())
                && event.getPlayer().getInventory().getItem(event.getHand()).getType() == Material.BUCKET;
    }

    private static String capitalized(String words) {
        return words.substring(0, 1).toUpperCase(Locale.ROOT) + words.substring(1);
    }

    private static void fillAnotherBucket(Player player) {
        var inventory = player.getInventory();
        if (!inventory.contains(Material.BUCKET)) {
            return;
        }
        inventory.removeItem(ItemStack.of(Material.BUCKET));
        inventory.addItem(ItemStack.of(Material.MILK_BUCKET))
                .values()
                .forEach(full -> player.getWorld().dropItem(player.getLocation(), full));
        player.sendActionBar(EXTRA_MILK);
    }
}
