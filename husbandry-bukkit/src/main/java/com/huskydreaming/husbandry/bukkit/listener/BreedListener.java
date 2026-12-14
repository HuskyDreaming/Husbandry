package com.huskydreaming.husbandry.bukkit.listener;

import com.huskydreaming.husbandry.bukkit.effect.AnimalSizes;
import com.huskydreaming.husbandry.bukkit.server.Messages;
import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import com.huskydreaming.husbandry.core.service.breeding.BreedingService;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;

/**
 * Lets only a female and a male have young, gives newborns their family and genes, and gives the parents the wait
 * their Fertility trait says.
 */
@RequiredArgsConstructor
public final class BreedListener implements Listener {

    private final Scheduling scheduling;
    private final Messages messages;
    private final BreedingService breeding;
    private final EffectService effects;
    private final AnimalSizes sizes;
    private final BukkitHolders holders;

    /**
     * Calls off a birth between two females or two males. The game then ends both animals' love mode, with no wait
     * before they can be fed again, and the player who fed them is told why.
     */
    @EventHandler(ignoreCancelled = true)
    public void onPair(EntityBreedEvent event) {
        var first = holders.animal(event.getMother());
        breeding.sharedSex(first, holders.animal(event.getFather())).ifPresent(sex -> {
            event.setCancelled(true);
            if (event.getBreeder() instanceof Player player) {
                var message = Text.of(TextKeys.sameSex(first.species(), sex));
                // On Folia the player may be in another region, so the message goes out on the player's own thread.
                scheduling.nextTick(player, () -> messages.actionBar(player, message));
            }
        });
    }

    /**
     * Runs last, after every other plugin has had its say, so a birth another plugin cancels is never recorded. The
     * newborn isn't in the world yet, but data saved on it now goes with it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        var young = breeding.breed(
                holders.animal(event.getMother()),
                holders.animal(event.getFather()),
                holders.animal(event.getEntity()));
        if (young.isEmpty()) {
            return;
        }
        sizes.update(event.getMother());
        sizes.update(event.getFather());
        sizes.update(event.getEntity());
        cooldown(event.getMother());
        cooldown(event.getFather());
    }

    /** The game starts a parent's breeding cooldown right after this event, so it changes a tick later. */
    private void cooldown(LivingEntity parent) {
        if (!(parent instanceof Ageable ageable)) {
            return;
        }
        scheduling.nextTick(parent, () -> {
            if (ageable.getAge() > 0) {
                ageable.setAge(effects.breedingCooldown(holders.animal(parent), ageable.getAge()));
            }
        });
    }
}
