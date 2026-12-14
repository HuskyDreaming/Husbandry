package com.huskydreaming.husbandry.paper.text;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;

/**
 * Husbandry's text, as keys into the language files (see {@link Languages}). Paper puts in the words from each
 * player's own language as it sends the text to them.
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
     * The words under this key, for an item. An item outlives Husbandry, so it also keeps the English words, which the
     * game shows if Husbandry is ever removed.
     */
    public static Component onItem(String key) {
        return Component.translatable().key(PREFIX + key).fallback(Languages.plainEnglish(key)).build();
    }
}
