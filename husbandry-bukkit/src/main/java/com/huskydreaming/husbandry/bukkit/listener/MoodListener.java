package com.huskydreaming.husbandry.bukkit.listener;

import com.huskydreaming.husbandry.bukkit.server.Messages;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import com.huskydreaming.husbandry.core.service.mood.MoodService;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityEnterLoveModeEvent;

/**
 * Changes animals' moods as they are treated: being fed by hand cheers one up, and being hurt upsets it. A miserable
 * animal eats what it is fed, but won't go into love mode until it is cheered up, and the player who fed it is told
 * why. How animals feel about their surroundings is in {@link com.huskydreaming.husbandry.bukkit.effect.Moods}.
 */
@RequiredArgsConstructor
public final class MoodListener implements Listener {

    private static final Component TOO_UNHAPPY = Text.of(TextKeys.BREEDING_TOO_UNHAPPY);

    private final MoodService moods;
    private final Messages messages;
    private final BukkitHolders holders;

    /**
     * An animal going into love mode, as when a player feeds it its food. Runs late, so that love mode another plugin
     * has called off isn't taken for a feeding. The game has used up the food by now, whether or not the animal goes
     * into love mode.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLove(EntityEnterLoveModeEvent event) {
        var animal = holders.animal(event.getEntity());
        var feeder = event.getHumanEntity();
        if (feeder != null) {
            moods.fedByHand(animal);
        }
        if (!moods.willBreed(animal)) {
            event.setCancelled(true);
            if (feeder instanceof Player player) {
                messages.actionBar(player, TOO_UNHAPPY);
            }
        }
    }

    /** Runs last, once nothing will stop the animal being hurt. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        if (event.getEntity() instanceof Animals && event.getFinalDamage() > 0) {
            moods.hurt(holders.animal(event.getEntity()));
        }
    }
}
