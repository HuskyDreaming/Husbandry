package com.huskydreaming.husbandry.bukkit.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Changes how many of one kind of item a list of drops holds, such as the wool a sheep drops when sheared. */
@UtilityClass
public class Drops {

    /**
     * The drops with as many of the counted items as {@code newCount} says, given how many there are now. Other
     * drops stay as they are. The counted items all become the kind of the first one, such as its wool colour.
     */
    public static List<ItemStack> recount(List<ItemStack> drops, Predicate<Material> counted, IntUnaryOperator newCount) {
        var kind = drops.stream().map(ItemStack::getType).filter(counted).findFirst();
        if (kind.isEmpty()) {
            return drops;
        }
        int count = drops.stream().filter(drop -> counted.test(drop.getType())).mapToInt(ItemStack::getAmount).sum();
        int wanted = newCount.applyAsInt(count);
        if (wanted == count) {
            return drops;
        }
        var result = new ArrayList<ItemStack>();
        drops.stream().filter(drop -> !counted.test(drop.getType())).forEach(result::add);
        int maxStack = kind.get().getMaxStackSize();
        for (int left = wanted; left > 0; left -= maxStack) {
            result.add(new ItemStack(kind.get(), Math.min(left, maxStack)));
        }
        return result;
    }
}
