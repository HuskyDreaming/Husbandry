package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.bukkit.server.EggTimer;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Chicken;
import org.bukkit.plugin.Plugin;

/**
 * Paper can set a chicken's egg timer, which the game saves with the chicken, so it holds after the chicken unloads.
 */
@RequiredArgsConstructor
public final class PaperEggTimer implements EggTimer {

    /** Over 3 years of ticks, so a rooster's egg timer never runs out, and it never even tries to lay. */
    public static final int NEVER = Integer.MAX_VALUE;

    private final Plugin plugin;
    private final EffectService effects;

    @Override
    public void stop(Chicken rooster) {
        rooster.setEggLayTime(NEVER);
    }

    /** The hen picks the time to her next egg after she lays, so that time changes a tick later. */
    @Override
    public int laid(Chicken hen, AnimalHolder animal, int eggs) {
        hen.getScheduler().run(plugin, _ -> hen.setEggLayTime(effects.eggTime(animal, hen.getEggLayTime())), null);
        return eggs;
    }
}
