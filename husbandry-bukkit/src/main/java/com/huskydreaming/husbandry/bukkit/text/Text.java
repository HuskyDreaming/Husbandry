package com.huskydreaming.husbandry.bukkit.text;

import java.util.Locale;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.translation.GlobalTranslator;

/**
 * Husbandry's text, as keys into the language files (see {@link Languages}). Paper puts in the words from each
 * player's own language as it sends most text to them, such as messages, but never text in an item: an item's name and
 * lore fall back on English (see {@link #onItem}), and a book's pages need their words put in before it opens (see
 * {@link #in}). Spigot puts in none of them, so Husbandry does it there (see
 * {@link com.huskydreaming.husbandry.bukkit.server.Messages}).
 */
@UtilityClass
public class Text {

    /** In front of every key, so Husbandry's never clash with the game's or another plugin's. */
    public static final String PREFIX = "husbandry.";

    /**
     * The words under this key, such as {@code ledger.item.name}.
     *
     * @param arguments what fills in the words' tags, each made with
     *     {@link net.kyori.adventure.text.minimessage.translation.Argument}, such as
     *     {@code Argument.component("name", name)} for {@code <name>}
     */
    public static Component of(String key, ComponentLike... arguments) {
        return Component.translatable(PREFIX + key, arguments);
    }

    /**
     * This text with Husbandry's words put in, in the language it speaks to a player whose game is in this locale. The
     * game's own words, such as an item's name, stay keys that the player's game puts in itself.
     */
    public static Component in(Locale locale, Component text) {
        return GlobalTranslator.render(text, locale);
    }

    /**
     * The words under this key, for an item. An item outlives Husbandry, so it also keeps the English words, which the
     * game shows if Husbandry is ever removed.
     */
    public static Component onItem(String key) {
        return Component.translatable().key(PREFIX + key).fallback(Languages.plainEnglish(key)).build();
    }
}
