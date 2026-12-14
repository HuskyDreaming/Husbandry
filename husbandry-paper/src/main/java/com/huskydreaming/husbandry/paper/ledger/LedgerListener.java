package com.huskydreaming.husbandry.paper.ledger;

import com.huskydreaming.husbandry.core.service.ledger.LedgerService;
import com.huskydreaming.husbandry.paper.crop.CropType;
import com.huskydreaming.husbandry.paper.effect.AnimalSizes;
import com.huskydreaming.husbandry.paper.storage.PaperHolders;
import com.huskydreaming.husbandry.paper.text.Text;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.inventory.Book;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

/** Opens an animal's or a crop's page when a player right-clicks it with the Farmer's Ledger. */
@RequiredArgsConstructor
public final class LedgerListener implements Listener {

    private final Plugin plugin;
    private final LedgerItem ledgerItem;
    private final LedgerService ledger;
    private final AnimalSizes sizes;
    private final PaperHolders holders;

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
                plugin.getSLF4JLogger().error("Couldn't write the Ledger page of {}", animal.describe(), failure);
                return;
            }
            // The page is finished in the background. A book can only be opened on the player's own thread, which on
            // Folia is the thread of the region they are in.
            player.getScheduler().run(plugin, _ -> open(player, LedgerBook.render(page)), null);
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
        open(player, page.get());
    }

    /**
     * Opens a page in the reader's own language. Paper sends the text of a book just as it is, so the words have to be
     * put in first, or the reader would see their keys.
     */
    private static void open(Player reader, Book page) {
        var locale = reader.locale();
        reader.openBook(page.pages(page.pages().stream().map(text -> Text.in(locale, text)).toList()));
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
