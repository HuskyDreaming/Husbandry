package com.huskydreaming.husbandry.paper.ledger;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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

    private static final Component NAME = Component.text("Farmer's Ledger");
    private static final List<Component> LORE = List.of(Component.text("Right-click an animal to read its page.")
            .color(NamedTextColor.GRAY)
            .decoration(TextDecoration.ITALIC, false));

    /** Marks a book as a Ledger, so renaming it on an anvil keeps it one. */
    private final NamespacedKey tag;
    private final NamespacedKey recipeKey;

    public LedgerItem(Plugin plugin) {
        tag = new NamespacedKey(plugin, "ledger");
        recipeKey = new NamespacedKey(plugin, "farmers_ledger");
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
