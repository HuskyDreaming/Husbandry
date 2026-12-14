package com.huskydreaming.husbandry.bukkit.effect;

import com.huskydreaming.husbandry.bukkit.server.ItemText;
import com.huskydreaming.husbandry.bukkit.text.Text;
import com.huskydreaming.husbandry.bukkit.text.TextKeys;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * The eggs of a hen with the double yolk trait, which hatch more chicks. They are marked, and say so on the item, so
 * they stack only with each other.
 */
public final class DoubleYolks {

    /** The name of the mark on a double-yolked egg. */
    private static final String MARK = "double_yolk";
    private static final List<Component> LORE = List.of(Text.onItem(TextKeys.DOUBLE_YOLK_EGG_LORE)
            .decoration(TextDecoration.ITALIC, false));

    private final NamespacedKey mark;
    private final ItemText text;

    public DoubleYolks(Plugin plugin, ItemText text) {
        mark = new NamespacedKey(plugin, MARK);
        this.text = text;
    }

    /** Makes these eggs double-yolked. */
    public void mark(ItemStack eggs) {
        var meta = eggs.getItemMeta();
        if (meta == null) {
            return;
        }
        text.lore(meta, LORE);
        meta.getPersistentDataContainer().set(mark, PersistentDataType.BOOLEAN, true);
        eggs.setItemMeta(meta);
    }

    public boolean isDoubleYolked(@Nullable ItemStack egg) {
        return egg != null && egg.hasItemMeta()
                && egg.getItemMeta().getPersistentDataContainer().has(mark, PersistentDataType.BOOLEAN);
    }
}
