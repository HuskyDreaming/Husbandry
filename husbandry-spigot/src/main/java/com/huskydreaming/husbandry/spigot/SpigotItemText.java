package com.huskydreaming.husbandry.spigot;

import com.huskydreaming.husbandry.bukkit.server.ItemText;
import com.huskydreaming.husbandry.bukkit.text.Text;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.ChatColor;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Spigot keeps an item's name and lore as plain strings with § codes, which can't hold Husbandry's keys, so its words
 * go on items in the server's language. The game's own names in them, such as a crop's, become words in English, as
 * Spigot only knows those.
 */
@RequiredArgsConstructor
final class SpigotItemText implements ItemText {

    private final Locale serverLanguage;

    @Override
    public void name(ItemMeta item, Component name) {
        item.setItemName(legacy(name));
    }

    @Override
    public void lore(ItemMeta item, List<Component> lore) {
        item.setLore(lore.stream().map(this::legacy).toList());
    }

    /** The same words, whatever their colors and styles. */
    @Override
    public boolean isNamed(ItemMeta item, Component name) {
        return item.hasItemName()
                && Objects.equals(ChatColor.stripColor(item.getItemName()), ChatColor.stripColor(legacy(name)));
    }

    private String legacy(Component text) {
        return BungeeText.legacy(Text.in(serverLanguage, text));
    }
}
