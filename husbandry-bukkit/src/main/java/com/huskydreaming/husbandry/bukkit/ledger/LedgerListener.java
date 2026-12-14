package com.huskydreaming.husbandry.bukkit.ledger;

import com.huskydreaming.husbandry.bukkit.crop.CropType;
import com.huskydreaming.husbandry.bukkit.effect.AnimalSizes;
import com.huskydreaming.husbandry.bukkit.server.Messages;
import com.huskydreaming.husbandry.bukkit.server.Scheduling;
import com.huskydreaming.husbandry.bukkit.storage.BukkitHolders;
import com.huskydreaming.husbandry.core.service.ledger.LedgerService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.inventory.Book;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.slf4j.Logger;

/** Opens an animal's or a crop's page when a player right-clicks it with the Farmer's Ledger. */
@RequiredArgsConstructor
public final class LedgerListener implements Listener {

    private final Scheduling scheduling;
    private final Messages messages;
    private final Logger logger;
    private final LedgerItem ledgerItem;
    private final LedgerService ledger;
    private final AnimalSizes sizes;
    private final BukkitHolders holders;

    @EventHandler(ignoreCancelled = true)
    public void onRead(PlayerInteractEntityEvent event) {
        var player = event.getPlayer();
        var inventory = player.getInventory();
        var item = inventory.getItem(event.getHand());
        if (!ledgerItem.isLedger(item)) {
            return;
        }
        var animal = holders.animal(event.getRightClicked());
        if (!ledger.hasPage(animal)) {
            return;
        }
        // Reading takes the place of whatever the click would have done, such as tying a lead.
        event.setCancelled(true);
        if (ledgerItem.refresh(item)) {
            inventory.setItem(event.getHand(), item);
        }
        var reading = ledger.read(animal);
        // Animals get their genes as they appear, but one Husbandry missed gets them from reading, and its size too.
        sizes.update(event.getRightClicked());
        reading.whenComplete((page, failure) -> {
            if (failure != null) {
                logger.error("Couldn't write the Ledger page of {}", animal.describe(), failure);
                return;
            }
            // The page is finished in the background. A book can only be opened on the player's own thread, which on
            // Folia is the thread of the region they are in.
            scheduling.nextTick(player, () -> messages.openBook(player, LedgerBook.render(page)));
        });
    }

    /**
     * Reads a planted crop, or the soil of bare farmland. Its page is on its own chunk, which the player's thread owns,
     * so it opens straight away.
     */
    @EventHandler(ignoreCancelled = true)
    public void onReadBlock(PlayerInteractEvent event) {
        var hand = event.getHand();
        var item = event.getItem();
        var block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || hand == null || block == null
                || !ledgerItem.isLedger(item)) {
            return;
        }
        var page = pageOf(block);
        if (page.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        var player = event.getPlayer();
        if (ledgerItem.refresh(item)) {
            player.getInventory().setItem(hand, item);
        }
        messages.openBook(player, page.get());
    }

    /** A crop's page, with the soil of the farmland under it, or bare farmland's. Other blocks have none. */
    private Optional<Book> pageOf(Block block) {
        long now = block.getWorld().getGameTime();
        var crop = CropType.ofBlock(block.getType());
        if (crop.isPresent()) {
            var farmland = holders.soil(block.getRelative(BlockFace.DOWN));
            return Optional.of(LedgerBook.render(ledger.read(holders.crop(block), crop.get().id(), farmland, now)));
        }
        if (block.getType() == Material.FARMLAND) {
            return Optional.of(LedgerBook.render(ledger.read(holders.soil(block), now)));
        }
        return Optional.empty();
    }

    /** Puts the Ledger in every player's recipe book, so they can find out how to make one. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipe(ledgerItem.recipeKey());
    }
}
