package com.huskydreaming.husbandry.bukkit.effect;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.bukkit.server.EggTimer;
import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Entity;

/**
 * Only hens lay, and a hen's Yield sets how often. Each kind of server sees to that its own way (see {@link EggTimer}).
 */
@RequiredArgsConstructor
public final class Laying {

    private final EffectService effects;
    private final EggTimer timer;
    private final Scheduling scheduling;
    private final BukkitHolders holders;

    /** Stops the chicken ever laying if these genes say it can't, because it is a rooster. */
    public void apply(Entity entity, Livestock genes) {
        if (entity instanceof Chicken chicken && !effects.givesMilkOrEggs(genes)) {
            timer.stop(chicken);
        }
    }

    /**
     * A chicken laying this many eggs. A rooster lays none, even one whose timer something else set going, and the game
     * picks the time to its next egg after this, so its timer is stopped again a tick later.
     *
     * @return how many eggs it lays, which may be none
     */
    public int lay(Chicken chicken, int eggs) {
        var animal = holders.animal(chicken);
        if (!effects.givesMilkOrEggs(animal)) {
            scheduling.nextTick(chicken, () -> timer.stop(chicken));
            return 0;
        }
        return timer.laid(chicken, animal, eggs);
    }
}
