package com.huskydreaming.husbandry.paper.ledger;

import static org.assertj.core.api.Assertions.assertThat;

import com.huskydreaming.husbandry.paper.HusbandryPlugin;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class LedgerItemTest {

    private ServerMock server;
    private HusbandryPlugin plugin;
    private LedgerItem ledgerItem;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(HusbandryPlugin.class);
        ledgerItem = new LedgerItem(plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aLedgerIsAMarkedBookThatDoesntStack() {
        var ledger = ledgerItem.create();

        assertThat(ledgerItem.isLedger(ledger)).isTrue();
        assertThat(ledger.getType()).isEqualTo(Material.BOOK);
        assertThat(ledger.getMaxStackSize()).isOne();
        assertThat(ledger.getItemMeta().hasLore()).isTrue();
    }

    @Test
    void aPlainBookIsNotALedger() {
        assertThat(ledgerItem.isLedger(ItemStack.of(Material.BOOK))).isFalse();
        assertThat(ledgerItem.isLedger(ItemStack.of(Material.WHEAT))).isFalse();
        assertThat(ledgerItem.isLedger(null)).isFalse();
    }

    @Test
    void aRenamedLedgerIsStillALedger() {
        var ledger = ledgerItem.create();
        ledger.editMeta(meta -> meta.displayName(net.kyori.adventure.text.Component.text("Sheep book")));

        assertThat(ledgerItem.isLedger(ledger)).isTrue();
    }

    @Test
    void theServerHasTheRecipeWhileHusbandryRuns() {
        var recipe = server.getRecipe(ledgerItem.recipeKey());

        assertThat(recipe).isInstanceOfSatisfying(ShapelessRecipe.class, shapeless -> {
            assertThat(shapeless.getChoiceList()).containsExactlyInAnyOrder(
                    new RecipeChoice.MaterialChoice(Material.BOOK), new RecipeChoice.MaterialChoice(Material.WHEAT));
            assertThat(ledgerItem.isLedger(shapeless.getResult())).isTrue();
        });

        server.getPluginManager().disablePlugin(plugin);

        assertThat(server.getRecipe(ledgerItem.recipeKey())).isNull();
    }

    @Test
    void playersFindTheRecipeInTheirRecipeBook() {
        var player = server.addPlayer();

        assertThat(player.getDiscoveredRecipes()).contains(ledgerItem.recipeKey());
    }
}
