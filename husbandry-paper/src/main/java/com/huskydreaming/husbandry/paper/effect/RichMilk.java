package com.huskydreaming.husbandry.paper.effect;

import com.huskydreaming.husbandry.core.service.effect.RareTraitService;
import com.huskydreaming.husbandry.core.storage.holder.AnimalHolder;
import com.huskydreaming.husbandry.paper.text.Text;
import com.huskydreaming.husbandry.paper.text.TextKeys;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.ItemLore;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** The milk of a cow with the rich milk trait: a milk bucket that also fills hunger when drunk. */
@RequiredArgsConstructor
public final class RichMilk {

    private final RareTraitService rareTraits;

    /** A bucket of this animal's milk: rich milk if it shows the trait, and plain milk otherwise. */
    public ItemStack bucketFrom(AnimalHolder animal) {
        return rareTraits.givesRichMilk(animal) ? create() : ItemStack.of(Material.MILK_BUCKET);
    }

    /** A new bucket of rich milk. */
    public ItemStack create() {
        var rules = rareTraits.rules();
        var milk = ItemStack.of(Material.MILK_BUCKET);
        milk.setData(DataComponentTypes.ITEM_NAME, Text.onItem(TextKeys.RICH_MILK_NAME));
        milk.setData(DataComponentTypes.LORE, ItemLore.lore()
                .addLine(Text.onItem(TextKeys.RICH_MILK_LORE).decoration(TextDecoration.ITALIC, false))
                .build());
        // A milk bucket is already drunk, and cures effects as it is. Food makes drinking it fill hunger too.
        milk.setData(DataComponentTypes.FOOD, FoodProperties.food()
                .nutrition(rules.richMilkNutrition())
                .saturation(rules.richMilkSaturation())
                .canAlwaysEat(true)
                .build());
        return milk;
    }

    /** Whether this is rich milk. */
    public static boolean isRichMilk(ItemStack item) {
        return item.getType() == Material.MILK_BUCKET && item.hasData(DataComponentTypes.FOOD);
    }
}
