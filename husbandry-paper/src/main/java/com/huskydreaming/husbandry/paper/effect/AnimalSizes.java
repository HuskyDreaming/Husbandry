package com.huskydreaming.husbandry.paper.effect;

import com.huskydreaming.husbandry.core.service.effect.EffectService;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.Plugin;

/**
 * Makes animals as big as their Size trait says, with a scale modifier of Husbandry's own. Animals get their size when
 * they get their genes, and again whenever they load, which also sizes animals tracked before sizes existed.
 */
public final class AnimalSizes implements Listener {

    private final EffectService effects;
    private final PaperHolders holders;
    private final NamespacedKey modifier;

    public AnimalSizes(Plugin plugin, EffectService effects, PaperHolders holders) {
        this.effects = effects;
        this.holders = holders;
        this.modifier = new NamespacedKey(plugin, "size");
    }

    /** Sets the animal's size from its genes. Calling it again replaces the size it set before. */
    public void update(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        var scale = living.getAttribute(Attribute.SCALE);
        if (scale == null) {
            return;
        }
        scale.removeModifier(modifier);
        var size = effects.size(holders.animal(entity));
        if (size != 1.0) {
            scale.addModifier(new AttributeModifier(modifier, size - 1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        event.getEntities().forEach(this::update);
    }

    NamespacedKey modifier() {
        return modifier;
    }
}
