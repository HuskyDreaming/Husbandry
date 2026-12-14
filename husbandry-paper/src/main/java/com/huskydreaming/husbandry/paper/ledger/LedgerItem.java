package com.huskydreaming.husbandry.paper.ledger;

import com.huskydreaming.husbandry.paper.text.Text;
import com.huskydreaming.husbandry.paper.text.TextKeys;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.recipe.CraftingBookCategory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * The Farmer's Ledger: a book that shows an animal's page when a player right-clicks the animal with it. Players craft
 * it from a book and wheat.
 */
public final class LedgerItem {

    /** The name of the mark that makes a book a Ledger. */
    private static final String TAG = "ledger";
    private static final String RECIPE = "farmers_ledger";
    private static final Component NAME = Text.onItem(TextKeys.LEDGER_NAME);
    private static final List<Component> LORE = List.of(Text.onItem(TextKeys.LEDGER_LORE)
            .decoration(TextDecoration.ITALIC, false));

    /** Marks a book as a Ledger, so renaming it on an anvil keeps it one. */
    private final NamespacedKey tag;
    private final NamespacedKey recipeKey;

    public LedgerItem(Plugin plugin) {
        tag = new NamespacedKey(plugin, TAG);
        recipeKey = new NamespacedKey(plugin, RECIPE);
    }

    /** A new Ledger. */
    public ItemStack create() {
        var ledger = ItemStack.of(Material.BOOK);
        ledger.editMeta(meta -> {
            meta.itemName(NAME);
            meta.lore(LORE);
            meta.setMaxStackSize(1);
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(tag, PersistentDataType.BOOLEAN, true);
        });
        return ledger;
    }

    /**
     * Gives a Ledger made before Husbandry spoke other languages the name and lore a new one gets, which read in each
     * player's own language.
     *
     * @return whether the Ledger changed
     */
    public boolean refresh(ItemStack ledger) {
        if (ledger.getItemMeta().itemName() instanceof TranslatableComponent name
                && name.key().equals(Text.PREFIX + TextKeys.LEDGER_NAME)) {
            return false;
        }
        ledger.editMeta(meta -> {
            meta.itemName(NAME);
            meta.lore(LORE);
        });
        return true;
    }

    public boolean isLedger(@Nullable ItemStack item) {
        return item != null
                && item.getType() == Material.BOOK
                && item.getPersistentDataContainer().has(tag, PersistentDataType.BOOLEAN);
    }

    /** A book and wheat, in any order, make a Ledger. */
    public ShapelessRecipe recipe() {
        var recipe = new ShapelessRecipe(recipeKey, create());
        recipe.addIngredient(Material.BOOK);
        recipe.addIngredient(Material.WHEAT);
        recipe.setCategory(CraftingBookCategory.MISC);
        return recipe;
    }

    public NamespacedKey recipeKey() {
        return recipeKey;
    }
}
