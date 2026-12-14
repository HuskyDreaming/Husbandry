package com.huskydreaming.husbandry.spigot;

import com.huskydreaming.husbandry.bukkit.server.Messages;
import com.huskydreaming.husbandry.bukkit.text.Text;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.translation.Translator;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

/**
 * Spigot sends BungeeCord's text, and never puts in a plugin's words for a player's language, so Husbandry's words are
 * put in first, in the player's own language, and the text turned into BungeeCord's (see {@link BungeeText}).
 */
final class SpigotMessages implements Messages {

    @Override
    public void actionBar(Player player, Component text) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, BungeeText.of(Text.in(localeOf(player), text)));
    }

    /** Opens the book as a written book only the reader has, which never reaches their inventory. */
    @Override
    public void openBook(Player reader, Book book) {
        var locale = localeOf(reader);
        var written = new ItemStack(Material.WRITTEN_BOOK);
        var meta = (BookMeta) written.getItemMeta();
        meta.setTitle(BungeeText.plain(Text.in(locale, book.title())));
        meta.setAuthor(BungeeText.plain(Text.in(locale, book.author())));
        meta.spigot().setPages(pages(book, locale));
        written.setItemMeta(meta);
        reader.openBook(written);
    }

    /** The book's pages, in this language. */
    static List<BaseComponent[]> pages(Book book, Locale locale) {
        return book.pages().stream()
                .map(page -> new BaseComponent[] {BungeeText.of(Text.in(locale, page))})
                .toList();
    }

    /**
     * The language the player's game is in, as it reports it, such as en_us. A player whose game hasn't said yet gets
     * the server's language.
     */
    static Locale localeOf(Player player) {
        var locale = Translator.parseLocale(player.getLocale().replace('-', '_'));
        return locale == null ? Locale.ROOT : locale;
    }
}
