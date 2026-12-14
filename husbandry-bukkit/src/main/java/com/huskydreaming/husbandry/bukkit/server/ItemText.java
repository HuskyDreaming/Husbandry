package com.huskydreaming.husbandry.bukkit.server;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.meta.ItemMeta;

/** Puts Husbandry's text on items, which each kind of server stores its own way. */
public interface ItemText {

    /** Gives the item this name, which names it in place of its kind, as an anvil can't change. */
    void name(ItemMeta item, Component name);

    /** Gives the item these lines of lore. */
    void lore(ItemMeta item, List<Component> lore);

    /** Whether the item has the name {@link #name} gives it for these words. */
    boolean isNamed(ItemMeta item, Component name);
}
