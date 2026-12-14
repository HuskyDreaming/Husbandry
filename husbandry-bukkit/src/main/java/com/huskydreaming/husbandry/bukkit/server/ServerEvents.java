package com.huskydreaming.husbandry.bukkit.server;

import com.huskydreaming.husbandry.bukkit.crop.CropType;
import com.huskydreaming.husbandry.bukkit.effect.DoubleYolks;
import com.huskydreaming.husbandry.bukkit.effect.Drops;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.crop.CropService;
import com.huskydreaming.husbandry.core.service.effect.EffectService;
import com.huskydreaming.husbandry.core.service.effect.RareTraitService;
import com.huskydreaming.husbandry.core.service.livestock.LivestockService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Sheep;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What Husbandry does when something happens that each kind of server reports its own way: Paper has events of its
 * own for these, and Spigot has other events, or none. The listeners in husbandry-paper and husbandry-spigot call
 * these.
 */
@RequiredArgsConstructor
public final class ServerEvents {

    private final LivestockService livestock;
    private final CropService crops;
    private final EffectService effects;
    private final RareTraitService rareTraits;
    private final DoubleYolks doubleYolks;
    private final BukkitHolders holders;

    /** A player named an animal with a name tag. The studbook gets the name, so its young show it in the Ledger. */
    public void named(Entity animal, @Nullable String name) {
        livestock.recordName(holders.animal(animal), name);
    }

    /**
     * An animal's name changed, on a server that says only what the name is now. The studbook gets the name it has, or
     * forgets the old one if it has none.
     */
    public void renamed(Entity animal) {
        var holder = holders.animal(animal);
        livestock.recordName(holder, holder.name());
    }

    /**
     * A block was broken with no drops Husbandry hears of, such as a crop washed away. A crop's strain goes with it.
     */
    public void broken(Block block) {
        if (CropType.ofBlock(block.getType()).isPresent()) {
            crops.forget(holders.crop(block));
        }
    }

    /**
     * What a sheep drops as it is shorn, where vanilla drops these: as much wool as its Yield says, and gold nuggets if
     * it has a golden fleece. Other drops stay as they are.
     */
    public List<ItemStack> shorn(Entity sheep, List<ItemStack> drops) {
        if (!(sheep instanceof Sheep)) {
            return drops;
        }
        var animal = holders.animal(sheep);
        var shorn = new ArrayList<>(Drops.recount(drops, Tag.WOOL::isTagged, count -> effects.produce(animal, count)));
        int nuggets = rareTraits.goldNuggets(animal);
        if (nuggets > 0) {
            shorn.add(new ItemStack(Material.GOLD_NUGGET, nuggets));
        }
        return shorn;
    }

    /** A thrown egg landing. A double-yolked one hatches more often, and more chicks. */
    public Hatch hatch(@Nullable ItemStack egg, Hatch vanilla) {
        if (!doubleYolks.isDoubleYolked(egg)) {
            return vanilla;
        }
        var hatching = rareTraits.hatches(vanilla.hatching());
        return new Hatch(hatching, hatching ? (byte) rareTraits.chicks(vanilla.chicks()) : vanilla.chicks());
    }

    /**
     * Whether a thrown egg hatches, and how many chicks.
     *
     * @param chicks a byte, as the events for eggs count them
     */
    public record Hatch(boolean hatching, byte chicks) {
    }
}
