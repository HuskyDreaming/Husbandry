package com.huskydreaming.husbandry.spigot;

import com.huskydreaming.husbandry.bukkit.server.ServerEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockShearEntityEvent;
import org.bukkit.event.entity.EntityDropItemEvent;
import org.bukkit.event.player.PlayerEggThrowEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Spigot's events for what Paper has events of its own for. Spigot has no event for a name tag naming an animal, nor
 * any that tells what a shorn sheep drops, so Husbandry watches for them in other ways.
 */
@RequiredArgsConstructor
final class SpigotListener implements Listener {

    private final Plugin plugin;
    private final ServerEvents events;
    /** The sheep being shorn this tick, and the wool each has dropped so far. Only touched on the main thread. */
    private final Map<UUID, List<ItemStack>> shearing = new HashMap<>();

    /**
     * A player using a name tag on an animal. Its name changes after this, so a tick later the studbook gets the name
     * it ends up with, if it changed.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onName(PlayerInteractEntityEvent event) {
        var tag = event.getPlayer().getInventory().getItem(event.getHand());
        if (tag.getType() != Material.NAME_TAG || !tag.hasItemMeta() || !tag.getItemMeta().hasDisplayName()) {
            return;
        }
        var animal = event.getRightClicked();
        var before = animal.getCustomName();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (animal.isValid() && !Objects.equals(before, animal.getCustomName())) {
                events.renamed(animal);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        shearing(event.getEntity());
    }

    /** A dispenser shearing a sheep. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(BlockShearEntityEvent event) {
        shearing(event.getEntity());
    }

    /** Wool falling from a sheep being shorn, which is caught, to drop with the Yield's count a tick later. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(EntityDropItemEvent event) {
        var caught = shearing.get(event.getEntity().getUniqueId());
        if (caught != null) {
            caught.add(event.getItemDrop().getItemStack());
            event.setCancelled(true);
        }
    }

    /** An egg, thrown by a player, landing. Spigot has no event for one a dispenser throws. */
    @EventHandler
    public void onThrow(PlayerEggThrowEvent event) {
        var hatch = events.hatch(event.getEgg().getItem(),
                new ServerEvents.Hatch(event.isHatching(), event.getNumHatches()));
        event.setHatching(hatch.hatching());
        event.setNumHatches(hatch.chicks());
    }

    /** The sheep is about to drop its wool. A tick later, it drops what the Yield and a golden fleece say instead. */
    private void shearing(Entity sheep) {
        if (!(sheep instanceof Sheep) || shearing.putIfAbsent(sheep.getUniqueId(), new ArrayList<>()) != null) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> shorn(sheep));
    }

    private void shorn(Entity sheep) {
        var caught = shearing.remove(sheep.getUniqueId());
        var where = sheep.getLocation();
        for (var drop : events.shorn(sheep, caught)) {
            sheep.getWorld().dropItemNaturally(where, drop);
        }
    }
}
