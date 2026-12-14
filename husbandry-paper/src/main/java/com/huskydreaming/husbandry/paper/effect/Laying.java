package com.huskydreaming.husbandry.paper.effect;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;

/**
 * Only hens lay. A rooster's egg timer is set so far off that it never runs out, so it never even tries to lay. The
 * game saves the timer with the chicken, so this holds after it unloads.
 */
@RequiredArgsConstructor
public final class Laying {

    /** Over 3 years of ticks, so a rooster's egg timer never runs out. */
    public static final int NEVER = Integer.MAX_VALUE;

    private final EffectService effects;

    /** Stops the chicken ever laying if these genes say it can't, because it is a rooster. */
    public void apply(Entity entity, Livestock genes) {
        if (entity instanceof Chicken chicken && !effects.givesMilkOrEggs(genes)) {
            chicken.setEggLayTime(NEVER);
        }
    }
}
