package com.huskydreaming.husbandry.paper;

import com.destroystokyo.paper.event.block.BlockDestroyEvent;
import com.destroystokyo.paper.event.entity.ThrownEggHatchEvent;
import com.huskydreaming.husbandry.bukkit.server.ServerEvents;
import com.huskydreaming.husbandry.paper.text.PlainNames;
import io.papermc.paper.event.player.PlayerNameEntityEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockShearEntityEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;

/** Paper's own events, and the drops only Paper's shear events carry, handed to Husbandry's handlers. */
@RequiredArgsConstructor
public final class PaperListener implements Listener {

    private final ServerEvents events;

    /** Runs last, so a name another plugin cancels or changes is recorded as it ends up. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onName(PlayerNameEntityEvent event) {
        events.named(event.getEntity(), PlainNames.of(event.getName()));
    }

    /** A block broken without a player, such as a crop knocked off trampled farmland. It drops ordinary seeds. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDestroy(BlockDestroyEvent event) {
        events.broken(event.getBlock());
    }

    @EventHandler(ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        event.setDrops(events.shorn(event.getEntity(), event.getDrops()));
    }

    /** A dispenser shearing a sheep. */
    @EventHandler(ignoreCancelled = true)
    public void onShear(BlockShearEntityEvent event) {
        event.setDrops(events.shorn(event.getEntity(), event.getDrops()));
    }

    /** An egg, thrown by a player or a dispenser, landing. */
    @EventHandler
    public void onHatch(ThrownEggHatchEvent event) {
        var hatch = events.hatch(event.getEgg().getItem(),
                new ServerEvents.Hatch(event.isHatching(), event.getNumHatches()));
        event.setHatching(hatch.hatching());
        event.setNumHatches(hatch.chicks());
    }
}
