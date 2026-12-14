package com.huskydreaming.husbandry.bukkit.effect;

import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.plugin.Plugin;

/**
 * Makes animals as big as their Size trait says, with a scale modifier of Husbandry's own. Setting a size again
 * replaces the one set before, so it can be called whenever an animal's genes are known.
 */
public final class AnimalSizes {

    /** The name of the attribute modifier that sets an animal's size. */
    private static final String MODIFIER = "size";

    private final EffectService effects;
    private final BukkitHolders holders;
    private final NamespacedKey modifier;

    public AnimalSizes(Plugin plugin, EffectService effects, BukkitHolders holders) {
        this.effects = effects;
        this.holders = holders;
        this.modifier = new NamespacedKey(plugin, MODIFIER);
    }

    /** Sets the animal's size from the genes saved on it. */
    public void update(Entity entity) {
        set(entity, effects.size(holders.animal(entity)));
    }

    /** Sets the animal's size from these genes, which were just read from it. */
    public void apply(Entity entity, Livestock genes) {
        set(entity, effects.size(genes));
    }

    private void set(Entity entity, double size) {
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        var scale = living.getAttribute(Attribute.SCALE);
        if (scale == null) {
            return;
        }
        scale.getModifiers().stream()
                .filter(old -> old.getKey().equals(modifier))
                .toList()
                .forEach(scale::removeModifier);
        if (size != 1.0) {
            scale.addModifier(new AttributeModifier(modifier, size - 1, AttributeModifier.Operation.MULTIPLY_SCALAR_1,
                    EquipmentSlotGroup.ANY));
        }
    }
}
