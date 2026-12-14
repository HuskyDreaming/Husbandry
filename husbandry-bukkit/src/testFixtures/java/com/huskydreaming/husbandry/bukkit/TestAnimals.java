package com.huskydreaming.husbandry.bukkit;

import com.huskydreaming.husbandry.api.model.Samples;
import com.huskydreaming.husbandry.api.model.genetics.GenePair;
import com.huskydreaming.husbandry.api.model.genetics.Genome;
import com.huskydreaming.husbandry.api.model.genetics.Sex;
import com.huskydreaming.husbandry.api.model.genetics.Trait;
import com.huskydreaming.husbandry.api.model.livestock.Livestock;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.repository.LivestockRepository;
import com.huskydreaming.husbandry.core.repository.holder.HolderLivestockRepository;
import com.huskydreaming.husbandry.core.service.livestock.SpeciesCatalog;
import com.huskydreaming.husbandry.core.storage.SafeDecoder;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;
import org.mockbukkit.mockbukkit.attribute.AttributeInstanceMock;
import org.mockbukkit.mockbukkit.entity.LivingEntityMock;
import org.slf4j.helpers.NOPLogger;

/** Animals for tests: tracked with a chosen star grade, and with the size modifier Husbandry gives them. */
public final class TestAnimals {

    private static final LivestockRepository LIVESTOCK =
            new HolderLivestockRepository(new SafeDecoder(NOPLogger.NOP_LOGGER));

    private TestAnimals() {
    }

    /** Makes the animal this sex, keeping the genes it has. */
    public static void sex(BukkitHolders holders, Entity entity, Sex sex) {
        var animal = holders.animal(entity);
        LIVESTOCK.save(animal, LIVESTOCK.find(animal).orElseThrow().toBuilder().sex(sex).build());
    }

    /** Makes Husbandry track the animal as a female founder with this many stars in every trait. */
    public static Livestock track(BukkitHolders holders, Entity entity, int grade) {
        var genes = GenePair.of(grade, grade);
        var animal = Samples.founder(entity.getUniqueId()).toBuilder()
                .species(entity.getType().key().value())
                .genome(Genome.builder()
                        .trait(Trait.SIZE, genes)
                        .trait(Trait.YIELD, genes)
                        .trait(Trait.FERTILITY, genes)
                        .build())
                .build();
        LIVESTOCK.save(holders.animal(entity), animal);
        return animal;
    }

    /**
     * Makes the animal show its species' rare trait, keeping its other genes. It gets two copies, so it shows the trait
     * whatever its sex.
     */
    public static Livestock showRareTrait(BukkitHolders holders, Entity entity) {
        var animal = holders.animal(entity);
        var genes = LIVESTOCK.find(animal).orElseThrow();
        var rareTrait = SpeciesCatalog.DEFAULT.find(genes.species()).orElseThrow().rareTrait();
        var showing = genes.toBuilder()
                .genome(genes.genome().toBuilder().rareTrait(rareTrait, Genome.TWO_COPIES).build())
                .build();
        LIVESTOCK.save(animal, showing);
        return showing;
    }

    /**
     * Takes away the genes Husbandry gave the animal when it spawned, as for an animal Husbandry hasn't seen, such as
     * one that appeared while it was off.
     */
    public static void forget(BukkitHolders holders, Entity entity) {
        LIVESTOCK.delete(holders.animal(entity));
    }

    /** The animal's genes, as Husbandry saved them on it. */
    public static Livestock genes(BukkitHolders holders, Entity entity) {
        return LIVESTOCK.find(holders.animal(entity)).orElseThrow();
    }

    /**
     * Gives a MockBukkit animal the scale attribute a real one always has, at vanilla's 1. MockBukkit has no default
     * value for scale, so its own {@code registerAttribute} can't add it, and this puts it in the mock's attribute map.
     */
    @SuppressWarnings("unchecked")
    public static void canScale(LivingEntity... entities) {
        try {
            var field = LivingEntityMock.class.getDeclaredField("attributes");
            field.setAccessible(true);
            for (var entity : entities) {
                var attributes = (Map<Attribute, AttributeInstanceMock>) field.get(entity);
                attributes.putIfAbsent(Attribute.SCALE, new AttributeInstanceMock(Attribute.SCALE, 1.0));
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("MockBukkit's animals have changed", exception);
        }
    }

    /** The size modifier Husbandry put on the animal, or null if it is normal size. */
    public static @Nullable AttributeModifier sizeModifier(Plugin plugin, LivingEntity entity) {
        AttributeInstance scale = entity.getAttribute(Attribute.SCALE);
        return scale == null ? null : scale.getModifier(new NamespacedKey(plugin, "size"));
    }
}
