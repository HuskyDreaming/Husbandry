package com.huskydreaming.husbandry.paper;

import com.huskydreaming.husbandry.bukkit.server.ItemText;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Paper keeps an item's text as Adventure's, so Husbandry's words stay keys, and each keeps its English for the game to
 * show (see {@link com.huskydreaming.husbandry.bukkit.text.Text#onItem}).
 */
final class PaperItemText implements ItemText {

    @Override
    public void name(ItemMeta item, Component name) {
        item.itemName(name);
    }

    @Override
    public void lore(ItemMeta item, List<Component> lore) {
        item.lore(lore);
    }

    /** Words under the same key are the same name, even if their English has changed since. */
    @Override
    public boolean isNamed(ItemMeta item, Component name) {
        if (!item.hasItemName()) {
            return false;
        }
        var has = item.itemName();
        if (name instanceof TranslatableComponent wanted && has instanceof TranslatableComponent named) {
            return wanted.key().equals(named.key());
        }
        return name.equals(has);
    }
}
