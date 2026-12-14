package com.huskydreaming.husbandry.bukkit.ledger;

import com.huskydreaming.husbandry.bukkit.server.ItemText;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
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
    /** One Ledger to a slot, as with a written book. */
    private static final int STACK_SIZE = 1;
    private static final Component NAME = Text.onItem(TextKeys.LEDGER_NAME);
    private static final List<Component> LORE = List.of(Text.onItem(TextKeys.LEDGER_LORE)
            .decoration(TextDecoration.ITALIC, false));

    /** Marks a book as a Ledger, so renaming it on an anvil keeps it one. */
    private final NamespacedKey tag;
    private final NamespacedKey recipeKey;
    private final ItemText text;

    public LedgerItem(Plugin plugin, ItemText text) {
        tag = new NamespacedKey(plugin, TAG);
        recipeKey = new NamespacedKey(plugin, RECIPE);
        this.text = text;
    }

    /** A new Ledger. */
    public ItemStack create() {
        var ledger = new ItemStack(Material.BOOK);
        var meta = ledger.getItemMeta();
        label(meta);
        meta.setMaxStackSize(STACK_SIZE);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(tag, PersistentDataType.BOOLEAN, true);
        ledger.setItemMeta(meta);
        return ledger;
    }

    /**
     * Gives a Ledger whose name and lore aren't the ones a new one gets the new ones, such as a Ledger made before
     * Husbandry spoke other languages.
     *
     * @return whether the Ledger changed
     */
    public boolean refresh(ItemStack ledger) {
        var meta = ledger.getItemMeta();
        if (meta == null || text.isNamed(meta, NAME)) {
            return false;
        }
        label(meta);
        ledger.setItemMeta(meta);
        return true;
    }

    public boolean isLedger(@Nullable ItemStack item) {
        return item != null
                && item.getType() == Material.BOOK
                && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(tag, PersistentDataType.BOOLEAN);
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

    private void label(ItemMeta meta) {
        text.name(meta, NAME);
        text.lore(meta, LORE);
    }
}
