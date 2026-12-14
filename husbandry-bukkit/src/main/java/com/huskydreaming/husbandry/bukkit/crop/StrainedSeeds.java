package com.huskydreaming.husbandry.bukkit.crop;

import com.huskydreaming.husbandry.api.model.crop.CropStrain;
import com.huskydreaming.husbandry.bukkit.server.ItemText;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.bukkit.text.Stars;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import com.huskydreaming.husbandry.core.service.crop.CropService;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemStack;

/**
 * Seeds that carry a strain, and show its star grades on the item. Seeds of one strain are alike, so they stack with
 * each other, and not with ordinary seeds or seeds of another strain.
 */
@RequiredArgsConstructor
public final class StrainedSeeds {

    private final CropService crops;
    private final BukkitHolders holders;
    private final ItemText text;

    /** The strain of these seeds, or empty if they are ordinary seeds or not this crop's. */
    public Optional<CropStrain> strainOf(ItemStack seeds, CropType crop) {
        if (!crop.isSeeds(seeds.getType())) {
            return Optional.empty();
        }
        return crops.find(holders.seed(seeds), crop.id());
    }

    /** Gives the seeds this strain and shows its stars on them. Changes this stack. */
    public void label(ItemStack seeds, CropStrain strain) {
        crops.give(holders.seed(seeds), strain);
        var meta = seeds.getItemMeta();
        if (meta != null) {
            text.lore(meta, lore(strain));
            seeds.setItemMeta(meta);
        }
    }

    private static List<Component> lore(CropStrain strain) {
        return CropStrain.TRAITS.stream()
                .map(trait -> Component.text()
                        .decoration(TextDecoration.ITALIC, false)
                        .append(Text.onItem(TextKeys.trait(trait)).color(NamedTextColor.GRAY))
                        .append(Component.space())
                        .append(Stars.onItem(strain.genome().grade(trait).orElse(0)))
                        .build())
                .map(Component.class::cast)
                .toList();
    }
}
