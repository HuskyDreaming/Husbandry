package com.huskydreaming.husbandry.spigot;

import com.huskydreaming.husbandry.bukkit.server.EggTimer;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Chicken;

/**
 * Spigot can't set a chicken's egg timer, so chickens try to lay at vanilla's times. A rooster's eggs are taken away
 * as they come, and a hen lays more or fewer each time, so that on average she lays as often as her Yield says.
 */
@RequiredArgsConstructor
final class SpigotEggTimer implements EggTimer {

    private final EffectService effects;

    /** Nothing to do: Husbandry takes away every egg a rooster lays (see {@link #laid}). */
    @Override
    public void stop(Chicken rooster) {
        // Spigot has no egg timer to stop.
    }

    @Override
    public int laid(Chicken hen, AnimalHolder animal, int eggs) {
        return effects.eggsAtVanillaTimes(animal, eggs);
    }
}
