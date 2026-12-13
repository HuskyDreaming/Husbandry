package com.huskydreaming.husbandry.paper.listener;

import com.huskydreaming.husbandry.core.service.breeding.BreedingService;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;

/** Gives every newborn genes from its parents. */
@RequiredArgsConstructor
public final class BreedListener implements Listener {

    private final BreedingService breeding;
    private final PaperHolders holders;

    /**
     * Runs last, after every other plugin has had its say, so a birth another plugin cancels is never recorded. The
     * newborn isn't in the world yet, but data saved on it now goes with it.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        breeding.breed(
                holders.animal(event.getMother()),
                holders.animal(event.getFather()),
                holders.animal(event.getEntity()));
    }
}
