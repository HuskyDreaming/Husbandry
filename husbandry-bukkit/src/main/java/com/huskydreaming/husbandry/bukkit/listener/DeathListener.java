package com.huskydreaming.husbandry.bukkit.listener;

import com.huskydreaming.husbandry.api.model.studbook.DeathCause;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import lombok.RequiredArgsConstructor;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

/** Marks animals dead in the studbook. Their entries stay, so their young still know them. */
@RequiredArgsConstructor
public final class DeathListener implements Listener {

    private final LivestockService livestock;
    private final BukkitHolders holders;

    /** Runs last, so a death another plugin cancels, such as a revive, is never recorded. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        var animal = event.getEntity();
        livestock.recordDeath(holders.animal(animal), causeOf(event.getDamageSource()));
    }

    private static DeathCause causeOf(DamageSource source) {
        return switch (source.getCausingEntity()) {
            case Player _ -> DeathCause.PLAYER;
            case null -> DeathCause.ENVIRONMENT;
            default -> DeathCause.MOB;
        };
    }
}
