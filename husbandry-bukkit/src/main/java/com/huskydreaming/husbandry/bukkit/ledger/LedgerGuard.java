package com.huskydreaming.husbandry.bukkit.ledger;

import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;

/**
 * Keeps a Ledger from being used up as a plain book. The Ledger is a book underneath, so without this a crafting
 * recipe such as a bookshelf, or an enchanting table, would take it as one.
 */
@RequiredArgsConstructor
public final class LedgerGuard implements Listener {

    private final LedgerItem ledgerItem;

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        var inventory = event.getInventory();
        if (Arrays.stream(inventory.getMatrix()).anyMatch(ledgerItem::isLedger)) {
            inventory.setResult(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEnchant(PrepareItemEnchantEvent event) {
        if (ledgerItem.isLedger(event.getItem())) {
            event.setCancelled(true);
        }
    }
}
