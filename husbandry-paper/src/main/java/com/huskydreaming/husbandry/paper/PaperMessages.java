package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.bukkit.server.Messages;
import com.huskydreaming.husbandry.bukkit.text.Text;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** Paper sends Adventure's text itself, putting in Husbandry's words in the player's own language. */
final class PaperMessages implements Messages {

    @Override
    public void actionBar(Player player, Component text) {
        player.sendActionBar(text);
    }

    /** Paper sends the text of a book just as it is, so the words have to be put in first, or the reader sees keys. */
    @Override
    public void openBook(Player reader, Book book) {
        var locale = reader.locale();
        reader.openBook(book.pages(book.pages().stream().map(page -> Text.in(locale, page)).toList()));
    }
}
