package com.huskydreaming.husbandry.bukkit.effect;

import com.huskydreaming.husbandry.bukkit.server.ItemText;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import com.huskydreaming.husbandry.core.service.effect.RareTraitService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import java.util.List;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** The milk of a cow with the rich milk trait: a milk bucket that also fills hunger when drunk. */
@RequiredArgsConstructor
public final class RichMilk {

    private final RareTraitService rareTraits;
    private final ItemText text;

    /** A bucket of this animal's milk: rich milk if it shows the trait, and plain milk otherwise. */
    public ItemStack bucketFrom(AnimalHolder animal) {
        return rareTraits.givesRichMilk(animal) ? create() : new ItemStack(Material.MILK_BUCKET);
    }

    /** A new bucket of rich milk. */
    public ItemStack create() {
        var rules = rareTraits.rules();
        var milk = new ItemStack(Material.MILK_BUCKET);
        var meta = milk.getItemMeta();
        text.name(meta, Text.onItem(TextKeys.RICH_MILK_NAME));
        text.lore(meta, List.of(Text.onItem(TextKeys.RICH_MILK_LORE).decoration(TextDecoration.ITALIC, false)));
        // A milk bucket is already drunk, and cures effects as it is. Food makes drinking it fill hunger too.
        var food = meta.getFood();
        food.setNutrition(rules.richMilkNutrition());
        food.setSaturation(rules.richMilkSaturation());
        food.setCanAlwaysEat(true);
        meta.setFood(food);
        milk.setItemMeta(meta);
        return milk;
    }

    /** Whether this is rich milk. */
    public static boolean isRichMilk(ItemStack item) {
        return item.getType() == Material.MILK_BUCKET && item.hasItemMeta() && item.getItemMeta().hasFood();
    }
}
